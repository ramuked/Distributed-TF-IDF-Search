package com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management;

import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import org.apache.zookeeper.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ServiceRegistry implements Watcher {
    private String currentZNodeName;
    private final ZooKeeper zooKeeper;
    private volatile List<String> allServiceAddresses =  Collections.emptyList();
    private final String serviceRegistryZNode;
    public synchronized List<String> getAllServiceAddresses() {
        return allServiceAddresses;
    }

    public ServiceRegistry(ZooKeeper zooKeeper, String serviceRegistryZNode) throws InterruptedException, KeeperException {
        this.zooKeeper = zooKeeper;
        this.serviceRegistryZNode = serviceRegistryZNode;
        createServiceRegistryZNode();
    }

    public void createServiceRegistryZNode() throws InterruptedException, KeeperException {
        if(zooKeeper.exists(serviceRegistryZNode, false) == null){
            zooKeeper.create(serviceRegistryZNode, new byte[]{}, ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.PERSISTENT);
        }
    }

    public void registerToCluster(String metadata){
        if (currentZNodeName != null) {
            System.out.println("Already registered to service registry");
            return;
        }
        try {
            this.currentZNodeName = zooKeeper.create(serviceRegistryZNode+"/n_", metadata.getBytes(),
                    ZooDefs.Ids.OPEN_ACL_UNSAFE, CreateMode.EPHEMERAL_SEQUENTIAL);
        } catch (KeeperException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        System.out.println("Registered to Service Registry!");
    }

    public void registerForUpdates(){
        try{
            updateAddressList();
        } catch (InterruptedException | KeeperException e) {
            throw new RuntimeException(e);
        }
    }
    public void unregisterFromCluster(){
        try {
            if(currentZNodeName != null && zooKeeper.exists(currentZNodeName, false) != null){
                zooKeeper.delete(currentZNodeName, -1);
            }
        } catch (KeeperException | InterruptedException e) {
            throw new RuntimeException(e);
        }
        System.out.println("Unregistered From Service Registry");
    }

    public void updateAddressList() throws InterruptedException, KeeperException {

            List<String> workerZNodes = zooKeeper.getChildren(Constants.NameSpaces.WORKER_NAMESPACE, this);
            List<String> addresses = new ArrayList<>(workerZNodes.size());
            for(String node : workerZNodes){
                String workerZNodeFullPath = Constants.NameSpaces.WORKER_NAMESPACE+"/"+node;
                byte[] data = zooKeeper.getData(workerZNodeFullPath, false, null);
                String address = new String(data, StandardCharsets.UTF_8);
                addresses.add(address);
            }
            this.allServiceAddresses = Collections.unmodifiableList(addresses);
            System.out.println("Cluster Addresses Are : ");
            System.out.println(allServiceAddresses);
        }

    @Override
    public void process(WatchedEvent event) {
        try{
            updateAddressList();
        } catch (InterruptedException | KeeperException e) {
            throw new RuntimeException(e);
        }
    }
}
