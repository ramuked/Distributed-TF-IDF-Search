package com.ramuked.distributedsystems.distributeddocumentsearch.networking;

import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;

public class WebServer {

    private final int port;
    private HttpServer server;
    private final OnRequestCallback onRequestCallback;

    public WebServer(int port, OnRequestCallback onRequestCallback){
        this.port = port;
        this.onRequestCallback = onRequestCallback;
    }

    public void startServer(){
        try {
            this.server = HttpServer.create(new InetSocketAddress(port), 0);
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        HttpContext statusContext = server.createContext(Constants.Endpoints.STATUS);
        HttpContext taskContext = server.createContext(onRequestCallback.getEndpoint());

        statusContext.setHandler(this::handleStatusCheckRequest);
        taskContext.setHandler(this::handleTaskRequest);

    }

    private void handleTaskRequest(HttpExchange httpExchange) throws IOException {
        if (!httpExchange.getRequestMethod().equalsIgnoreCase(Constants.HttpRequestTypes.POST)){
            System.out.println("Wrong HTTP Request for Endpoint : "+httpExchange.getRequestURI());
            httpExchange.close();
            return;
        }
        byte[] responseBytes = onRequestCallback.handleRequest(httpExchange.getRequestBody().readAllBytes());
        sendResponse(responseBytes, httpExchange);
    }

    private void handleStatusCheckRequest(HttpExchange httpExchange) throws IOException {
        if (!httpExchange.getRequestMethod().equalsIgnoreCase(Constants.HttpRequestTypes.GET)){
            System.out.println("Wrong HTTP Request for Endpoint : "+httpExchange.getRequestURI());
            httpExchange.close();
            return;
        }
        String response = "Server is Alive";
        sendResponse(response.getBytes(), httpExchange);
    }

    private void sendResponse(byte[] responseBytes, HttpExchange httpExchange) throws IOException {
        httpExchange.sendResponseHeaders(200, responseBytes.length);
        OutputStream outputStream = httpExchange.getResponseBody();
        outputStream.write(responseBytes);
        outputStream.flush();
        outputStream.close();
    }

    public void stop() {
        server.stop(10);
    }

}
