package com.ramuked.distributedsystems.distributeddocumentsearch.networking;

import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.proto.SearchModel;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.util.JsonFormat;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.Executors;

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
        System.out.println("task endpoint"+onRequestCallback.getEndpoint());
        HttpContext taskContext = server.createContext(onRequestCallback.getEndpoint());
        statusContext.setHandler(this::handleStatusCheckRequest);
        taskContext.setHandler(this::handleTaskRequest);
        System.out.println("Server Starting...");

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Server Started...");

    }

    private void handleTaskRequest(HttpExchange httpExchange) throws IOException {
        System.out.println("Request URI Recieved " +httpExchange.getRequestURI());

        if (!httpExchange.getRequestMethod().equalsIgnoreCase(Constants.HttpRequestTypes.POST)){
            System.out.println("Wrong HTTP Request for Endpoint : "+httpExchange.getRequestURI());
            httpExchange.close();
            return;
        }
        String contentType = httpExchange.getRequestHeaders().getFirst("Content-Type");
        byte[] requestBytes;
        if(contentType != null && contentType.contains("application/json")){
            System.out.println("Received JSON REQUEST");
            ObjectMapper mapper = new ObjectMapper();
            Map<String, String> jsonMap = mapper.readValue(httpExchange.getRequestBody(), Map.class);
            String query = jsonMap.getOrDefault("searchQuery", "");
            SearchModel.Request protoRequest = SearchModel.Request.newBuilder().setSearchQuery(query).build();
            requestBytes = protoRequest.toByteArray();
        }else{
            System.out.println("Received PROTO REQUEST");

            requestBytes = httpExchange.getRequestBody().readAllBytes();
        }
        byte[] responseBytes = onRequestCallback.handleRequest(requestBytes);
        System.out.println("Response Formed");
        if(contentType != null && contentType.contains("application/json")){
            try {
                System.out.println("Forming JSON RESPONSE");
                SearchModel.Response protoResponse = SearchModel.Response.parseFrom(responseBytes);
                String jsonResponse = JsonFormat.printer().print(protoResponse);
                System.out.println("JSON RESPONSE FORMED");
                sendResponse(jsonResponse.getBytes(), httpExchange, "application/json");
            } catch (Exception e) {
                e.printStackTrace();
                // fallback: send raw bytes or error message to client
                sendResponse(responseBytes, httpExchange, "application/octet-stream");
            }
        }
        else {
            sendResponse(responseBytes, httpExchange,
                    contentType != null ? contentType : "application/octet-stream");
        }
    }

    private void handleStatusCheckRequest(HttpExchange httpExchange) throws IOException {
        if (!httpExchange.getRequestMethod().equalsIgnoreCase(Constants.HttpRequestTypes.GET)){
            System.out.println("Wrong HTTP Request for Endpoint : "+httpExchange.getRequestURI());
            httpExchange.close();
            return;
        }
        System.out.println("Received Status Check Request");
        String response = "Server is Alive";
        sendResponse(response.getBytes(), httpExchange, null);
    }

    private void sendResponse(byte[] responseBytes, HttpExchange httpExchange, String contentType) throws IOException {
        if(contentType != null)
            httpExchange.getResponseHeaders().set("Content-Type", contentType);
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
