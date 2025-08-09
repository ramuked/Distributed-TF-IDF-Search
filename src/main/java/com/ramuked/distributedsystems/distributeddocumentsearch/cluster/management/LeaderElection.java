package com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management;

import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import org.apache.zookeeper.*;
import org.apache.zookeeper.data.Stat;

import java.util.Collections;
import java.util.List;


public class LeaderElection implements Watcher {

    private String currentZNodeName;
    private final ZooKeeper zooKeeper;
    private final OnElectionCallback onElectionCallback;

    public LeaderElection(ZooKeeper zooKeeper, OnElectionCallback onElectionCallback) throws InterruptedException, KeeperException {
        this.zooKeeper = zooKeeper;
        this.onElectionCallback = onElectionCallback;
        volunteerForLeadership();
    }

    private void volunteerForLeadership() throws InterruptedException, KeeperException {
        if(zooKeeper.exists(Constants.NameSpaces.ELECTION_NAMESPACE, false) == null){
            try {
                zooKeeper.create(Constants.NameSpaces.ELECTION_NAMESPACE, new byte[]{},ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);
            } catch (KeeperException.NodeExistsException e) {
                System.out.println("Election Node Already Created");
            }
        }

        String zNodePrefix = Constants.NameSpaces.ELECTION_NAMESPACE+"/c_";
        String zNodeFullPath = zooKeeper.create(zNodePrefix, new byte[]{}, ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL_SEQUENTIAL);
        currentZNodeName =  zNodeFullPath.replace( Constants.NameSpaces.ELECTION_NAMESPACE + "/", "");
    }

    public void reElectLeader() throws InterruptedException, KeeperException {
        Stat predecessorStat = null;
        String predecessorZNodeName = null;
        while(predecessorStat == null){
            List<String> children = zooKeeper.getChildren(Constants.NameSpaces.ELECTION_NAMESPACE, false);
            Collections.sort(children);
            System.out.println("Total Nodes : "+children.size());
            String smallestChild = children.get(0);
            if(smallestChild.equals(currentZNodeName)){
                System.out.println("Elected to be the Leader Node");
                onElectionCallback.onElectedToBeLeader();
                return;
            }
            else{
                int predecessorIndex = Collections.binarySearch(children, currentZNodeName) - 1;
                predecessorZNodeName = children.get(predecessorIndex);
                //watch predecessor znode
                predecessorStat = zooKeeper.exists(Constants.NameSpaces.ELECTION_NAMESPACE+"/"+predecessorZNodeName, this);
            }
        }
        System.out.println("Not the Leader Node");
        System.out.println("Watching Predecessor Znode : "+predecessorZNodeName);
        onElectionCallback.onWorker();
    }

    @Override
    public void process(WatchedEvent event) {
        switch (event.getType()){
            case NodeDeleted:
                try {
                    reElectLeader();
                } catch (InterruptedException | KeeperException e) {
                    throw new RuntimeException(e);
                }
                break;
        }
    }
}
