package com.ramuked.distributedsystems.distributeddocumentsearch.search;

import com.google.protobuf.InvalidProtocolBufferException;
import com.ramuked.distributedsystems.distributeddocumentsearch.cluster.management.ServiceRegistry;
import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.DocumentData;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.Result;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.SerializationUtils;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.Task;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.proto.SearchModel;
import com.ramuked.distributedsystems.distributeddocumentsearch.networking.OnRequestCallback;
import com.ramuked.distributedsystems.distributeddocumentsearch.networking.WebClient;

import java.io.File;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class SearchCoordinator implements OnRequestCallback {

    private final ServiceRegistry workerServiceRegistry;
    private final WebClient webClient;
    private final List<String> documents;
    public SearchCoordinator(ServiceRegistry workerServiceRegistry, WebClient webClient){
        this.webClient = webClient;
        this.workerServiceRegistry = workerServiceRegistry;
        this.documents = readDocumentList();
    }

    @Override
    public byte[] handleRequest(byte[] requestPayload) {
        try{
            SearchModel.Request request = SearchModel.Request.parseFrom(requestPayload);
            SearchModel.Response response = createResponse(request);
            return response.toByteArray();

        } catch (InvalidProtocolBufferException e) {
            System.out.println("Error while Handling Request");
            e.printStackTrace();
            return SearchModel.Response.getDefaultInstance().toByteArray();
        }


    }

    @Override
    public String getEndpoint() {
        return Constants.Endpoints.SEARCH;
    }
    private SearchModel.Response createResponse(SearchModel.Request request){
        SearchModel.Response.Builder searchResponse = SearchModel.Response.newBuilder();

        System.out.println("Received search query : "+request.getSearchQuery());
        List<String> searchTerms = TFIDF.getWordsFromLine(request.getSearchQuery());

        List<String> workers =  workerServiceRegistry.getAllServiceAddresses();
        if(workers.isEmpty()){
            System.out.println("No Workers currently available");
            return searchResponse.build();
        }

        List<Task> tasks = createTasks(workers.size(), searchTerms);

        List<Result> results = sendTaskToWorkers(workers, tasks);
        List<SearchModel.Response.DocumentStats> sortedDocuments = aggregateResults(results, searchTerms);

        searchResponse.addAllRelevantDocuments(sortedDocuments);
        return searchResponse.build();
    }

    private List<SearchModel.Response.DocumentStats> aggregateResults(List<Result> results, List<String> terms){
        Map<String, DocumentData> allDocumentResults = new HashMap<>();
        for(Result result : results){
            System.out.println(result.getDocumentToDocumentData());
            allDocumentResults.putAll(result.getDocumentToDocumentData());
        }

        Map<Double, List<String>> scoreToDocuments = TFIDF.getDocumentsSortedByScore(terms, allDocumentResults);

        return sortDocumentsByScore(scoreToDocuments);
    }
    private List<SearchModel.Response.DocumentStats> sortDocumentsByScore(Map<Double,List<String>> scoreToDocuments){
        List<SearchModel.Response.DocumentStats> sortedDocumentsStatsList = new ArrayList<>();
        for(Map.Entry<Double, List<String>> docScorePair : scoreToDocuments.entrySet()){
            double score = docScorePair.getKey();
            for(String document  : docScorePair.getValue()){
                System.out.println("Document "+ document +" score: "+score);

                File documentPath = new File(document);
                SearchModel.Response.DocumentStats documentStats = SearchModel.Response.DocumentStats.newBuilder().
                        setScore(score).setDocumentName(documentPath.getName()).
                        setDocumentSize(documentPath.length()).build();
                sortedDocumentsStatsList.add(documentStats);
            }
        }
        return sortedDocumentsStatsList;
    }

    private List<Result> sendTaskToWorkers(List<String> workers, List<Task> tasks){
        CompletableFuture<Result>[] futures = new CompletableFuture[workers.size()];
        for(int i = 0; i < workers.size(); i++){
            String worker = workers.get(i);
            Task task = tasks.get(i);
            byte[] payload = SerializationUtils.serialize(task);
            futures[i] = webClient.sendTask(worker, payload);
        }

        List<Result> results = new ArrayList<>();
        for(CompletableFuture<Result> future : futures){
            try {
                Result result = future.get();
                results.add(result);
            } catch (InterruptedException | ExecutionException e) {
                throw new RuntimeException(e);
            }

        }
        System.out.printf("Received %d/%d results \n",results.size(), tasks.size());
        return results;
    }

    private List<Task> createTasks(int numOfWorkers, List<String> searchTerms){
        List<List<String>> workerDocuments = splitDocumentList(numOfWorkers, documents);
        List<Task> tasks = new ArrayList<>();
        for(List<String> documentsForWorker : workerDocuments){
            Task task = new Task(searchTerms, documentsForWorker);
            tasks.add(task);
        }
        return tasks;
    }

    private static List<List<String>> splitDocumentList(int numberOfWorkers, List<String> documents){
        int numberOfDocumentsPerWorker = (documents.size() + numberOfWorkers - 1)/numberOfWorkers;
        System.out.println("Total Documents :" +documents.size());
        System.out.println("Num Workers :"+numberOfWorkers);
        System.out.println("Number Of Documents Per Worker : "+ numberOfDocumentsPerWorker);
        List<List<String>> workersDocuments = new ArrayList<>();
        for(int i = 0; i < numberOfWorkers; i++){
            int firstDocumentIndex = i * numberOfDocumentsPerWorker;
            int lastDocumentIndexExclusive = Math.min(documents.size() - 1, firstDocumentIndex + numberOfDocumentsPerWorker);
            if(firstDocumentIndex >= lastDocumentIndexExclusive){
                break;
            }
            List<String> currentWorkerDocuments = new ArrayList<>(documents.subList(firstDocumentIndex, lastDocumentIndexExclusive));
            workersDocuments.add(currentWorkerDocuments);

        }
        return workersDocuments;
    }

    private static List<String> readDocumentList(){
        File documentsDirectory = new File(Constants.Directory.BOOK_DIRECTORY);
        return Arrays.stream(Objects.requireNonNull(documentsDirectory.list())).map(documentName -> "/"+documentName).toList();

    }
}
