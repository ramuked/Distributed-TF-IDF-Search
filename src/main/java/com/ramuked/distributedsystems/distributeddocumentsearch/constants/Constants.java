package com.ramuked.distributedsystems.distributeddocumentsearch.constants;

public class Constants {
    private Constants (){}

    public static final class NameSpaces{
        public static final String ELECTION_NAMESPACE = "/election";
        public static final String REGISTRY_NAMESPACE = "/registry";
        public static final String WORKER_NAMESPACE = "/workers_service_registry";
        public static final String COORDINATOR_NAMESPACE = "/coordinators_service_registry";

    }

    public static final class Addresses{
        public static final String ZOOKEEPER_ADDRESS = "localhost:2181";
    }

    public static final class TimeOuts{
        public static final int ZOOKEEPER_TIMEOUT = 3000;
    }

    public static final class Endpoints{
        public static final String STATUS = "/status";
        public static final String TASK = "/task";
        public static final String SEARCH = "/search";
    }


    public static final class HttpRequestTypes{
        public static final String GET = "get";
        public static final String POST = "post";
        public static final String PUT = "put";
    }

    public static final class Directory{
        public static final String BOOK_DIRECTORY = "./resources/books/";
    }
}
