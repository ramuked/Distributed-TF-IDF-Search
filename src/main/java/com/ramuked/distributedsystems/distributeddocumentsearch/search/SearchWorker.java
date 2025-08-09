package com.ramuked.distributedsystems.distributeddocumentsearch.search;

import com.ramuked.distributedsystems.distributeddocumentsearch.constants.Constants;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.DocumentData;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.Result;
import com.ramuked.distributedsystems.distributeddocumentsearch.model.SerializationUtils;

import com.ramuked.distributedsystems.distributeddocumentsearch.model.Task;
import com.ramuked.distributedsystems.distributeddocumentsearch.networking.OnRequestCallback;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.util.Collections;
import java.util.List;

public class SearchWorker implements OnRequestCallback {

    @Override
    public byte[] handleRequest(byte[] requestPayload) {
        System.out.println("Received Some Task");
        Task task = (Task) SerializationUtils.deserialize(requestPayload);
        System.out.println("Search Terms:"+task.getSearchTerms());
        System.out.println("Documents :"+task.getDocuments());
        Result result = createResult(task);
        return SerializationUtils.serialize(result);
    }

    private Result createResult(Task task){
         List<String> documents = task.getDocuments();
         System.out.println("Number Of Documents : "+documents.size());
         Result result = new Result();
         for(String document : documents){
             List<String> words = parseWordsFromDocuments(document);
             DocumentData documentData = TFIDF.createDocumentData(words, task.getSearchTerms());
             result.addDocumentData(document, documentData);
         }
         return result;
    }

    private List<String> parseWordsFromDocuments(String document){
        try{
            FileReader fileReader  =new FileReader(Constants.Directory.BOOK_DIRECTORY+document);
            BufferedReader bufferedReader = new BufferedReader(fileReader);
            List<String> lines = bufferedReader.lines().toList();
            List<String> words = TFIDF.getWordsFromDocument(lines);
            return words;
        }catch (FileNotFoundException e){
            e.printStackTrace();
            return Collections.emptyList();
        }
    }

    @Override
    public String getEndpoint() {
        return Constants.Endpoints.TASK;
    }
}
