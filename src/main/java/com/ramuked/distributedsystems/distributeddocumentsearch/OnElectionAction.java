package com.ramuked.distributedsystems.distributeddocumentsearch;

import com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management.OnElectionCallback;
import com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management.ServiceRegistry;
import com.ramuked.distributedsystems.distributeddocumentsearch.networking.WebClient;
import com.ramuked.distributedsystems.distributeddocumentsearch.networking.WebServer;
import com.ramuked.distributedsystems.distributeddocumentsearch.search.SearchCoordinator;
import com.ramuked.distributedsystems.distributeddocumentsearch.search.SearchWorker;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class OnElectionAction implements OnElectionCallback {
    private final ServiceRegistry workerServiceRegistry;
    private final ServiceRegistry coordinatorsServiceRegistry;

    private final int port;
    private WebServer webServer;
    public OnElectionAction(ServiceRegistry workerServiceRegistry, ServiceRegistry coordinatorsServiceRegistry, int port){
        this.workerServiceRegistry = workerServiceRegistry;
        this.coordinatorsServiceRegistry = coordinatorsServiceRegistry;
        this.port = port;
    }

    @Override
    public void onElectedToBeLeader(){
        workerServiceRegistry.unregisterFromCluster();
        workerServiceRegistry.registerForUpdates();
        if(webServer != null){
            webServer.stop();

        }

        SearchCoordinator searchCoordinator = new SearchCoordinator(workerServiceRegistry, new WebClient());
        webServer = new WebServer(port, searchCoordinator);
        webServer.startServer();

        try {
            String currentServerAddress = String.format("http://%s:%d%s", InetAddress.getLocalHost().getCanonicalHostName(), port, searchCoordinator.getEndpoint());
            coordinatorsServiceRegistry.registerToCluster(currentServerAddress);
        } catch (UnknownHostException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public void onWorker(){
        SearchWorker searchWorker = new SearchWorker();
        if (webServer == null) {
            webServer = new WebServer(port, searchWorker);
            webServer.startServer();
        }

        try {
            String currentServerAddress = String.format("http://%s:%d%s", InetAddress.getLocalHost().getCanonicalHostName(), port, searchWorker.getEndpoint());
            workerServiceRegistry.registerToCluster(currentServerAddress);

        } catch (UnknownHostException e) {
            throw new RuntimeException(e);
        }
    }
}
