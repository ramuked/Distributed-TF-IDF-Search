package com.ramuked.distributedsystems.distributeddocumentsearch.networking;

import com.ramuked.distributedsystems.distributeddocumentsearch.model.Result;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.SerializationUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.CompletableFuture;

public class WebClient {
    private final HttpClient client;
    public WebClient(){
        this.client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
    }

    public CompletableFuture<Result> sendTask(String url, byte[] requestPayload){
        System.out.println("Sending Task to " +url);
        HttpRequest httpRequest = HttpRequest.newBuilder().header("Content-Type", "application/octet-stream").POST(HttpRequest.BodyPublishers.ofByteArray(requestPayload)).uri(URI.create(url)).build();
        return client.sendAsync(httpRequest, HttpResponse.BodyHandlers.ofByteArray()).thenApply(HttpResponse::body).thenApply(responseBody -> (Result) SerializationUtils.deserialize(responseBody));
    }
}
