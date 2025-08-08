package com.ramuked.distributedsystems.distributeddocumentsearch;

import com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management.LeaderElection;
import com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management.OnElectionCallback;
import com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management.ServiceRegistry;
import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import org.apache.zookeeper.KeeperException;
import org.apache.zookeeper.WatchedEvent;
import org.apache.zookeeper.Watcher;
import org.apache.zookeeper.ZooKeeper;

import java.io.IOException;

public class Application implements Watcher {
    private ZooKeeper zooKeeper;
    public static void main(String[] args) throws IOException, InterruptedException, KeeperException {
        int currentServerPort = 8080;
        if (args.length == 1){
            currentServerPort = Integer.parseInt(args[0]);
        }
        Application application = new Application();
        ZooKeeper zooKeeper = application.connectToZooKeeper();

        ServiceRegistry workerServiceRegistry = new ServiceRegistry(zooKeeper, Constants.NameSpaces.WORKER_NAMESPACE);
        ServiceRegistry coordinatorServiceRegistry = new ServiceRegistry(zooKeeper, Constants.NameSpaces.COORDINATOR_NAMESPACE);
        OnElectionCallback onElectionAction = new OnElectionAction(workerServiceRegistry, coordinatorServiceRegistry, currentServerPort);
        LeaderElection leaderElection = new LeaderElection(zooKeeper, onElectionAction);
        leaderElection.reElectLeader();

        application.run();
        application.close();
        System.out.println("Disconnected From ZooKeeper, Exiting Application");
    }

    public ZooKeeper connectToZooKeeper() throws IOException {

        return zooKeeper =new ZooKeeper(Constants.Addresses.ZOOKEEPER_ADDRESS, Constants.TimeOuts.ZOOKEEPER_TIMEOUT, this);
    }

    public void run() throws InterruptedException {
        synchronized (zooKeeper){
            zooKeeper.wait();
        }
    }

    public void close() throws InterruptedException {
        zooKeeper.close();
    }

    @Override
    public void process(WatchedEvent event) {
    }
}
