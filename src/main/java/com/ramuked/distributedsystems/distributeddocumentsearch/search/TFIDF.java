package com.ramuked.distributedsystems.distributeddocumentsearch.search;

import com.ramuked.distributedsystems.distributeddocumentsearch.model.DocumentData;

import javax.print.Doc;
import java.lang.reflect.Array;
import java.util.*;

public class TFIDF {
    public static double calculateTermFrequency(List<String> words, String term){

        int termCount = 0;
        for(String word : words){
            if(word.equalsIgnoreCase(term)){
                termCount++;
            }
        }
        System.out.println("Term Count: "+term+" "+termCount);
        double termFrequency = (double) termCount / (double)words.size();
        System.out.println("Term Frequency: "+term+" "+termFrequency);
        return termFrequency;
    }

    public static DocumentData createDocumentData(List<String> words, List<String> terms){
        DocumentData documentData = new DocumentData();
        for(String term : terms){
            documentData.putTermFrequency(term, calculateTermFrequency(words, term));
        }
        System.out.println(documentData.getTermFrequency());
        return documentData;
    }

    public static double getInverseDocumentFrequency(String term, Map<String, DocumentData> documentResults){
        double numDocs = 0;
        for(String document : documentResults.keySet()){
            DocumentData documentData = documentResults.get(document);
            if(documentData.getFrequency(term) > 0){
                numDocs += 1;
            }
        }
        return numDocs == 0?0.0:Math.log10(documentResults.size()/numDocs);
    }

    private static Map<String, Double> getTermToInverseDocumentFrequncyMap(List<String> terms, Map<String, DocumentData> documentResults){
        Map<String, Double> inverseDocumentFrequencies = new HashMap<>();
        for(String term : terms){
            inverseDocumentFrequencies.put(term, getInverseDocumentFrequency(term, documentResults));
        }
        return inverseDocumentFrequencies;
    }

    private static double calculateDocumentScore(List<String> terms, DocumentData documentData, Map<String, Double> termToIDF){
        double score = 0;
        for(String term : terms){
            double termFrequency = documentData.getFrequency(term);
            double termScore = termFrequency * termToIDF.get(term);
            score += termScore;
        }
        return score;
    }

    public static Map<Double, List<String>> getDocumentsSortedByScore(List<String> terms, Map<String, DocumentData> documentResults){
        TreeMap<Double, List<String>> scoreToDocuments = new TreeMap<>();
        Map<String, Double> termsToInverseDocumentFrequencies = getTermToInverseDocumentFrequncyMap(terms, documentResults);

        for(String document : documentResults.keySet()){
            DocumentData documentData = documentResults.get(document);
            double score = calculateDocumentScore(terms, documentData, termsToInverseDocumentFrequencies);
            List<String> documents = scoreToDocuments.getOrDefault(score, new ArrayList<>());
            documents.add(document);
            scoreToDocuments.put(score,documents);
        }
        return scoreToDocuments.descendingMap();
    }


    public static List<String> getWordsFromLine(String line){
        String[] words = line.split("(\\.)+|(,)+|( )+|(-)+|(\\?)+|(!)+|(;)+|(:)+|(/d)+|(/n)+");
        return Arrays.asList(words);
    }

    public static List<String> getWordsFromDocument(List<String> lines){
        List<String> words = new ArrayList<>();
        for(String line : lines){
            words.addAll(getWordsFromLine(line));
        }
        return words;
    }
}
