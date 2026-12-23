package com.example.smartwaste.data.remote;

import android.content.Context;
import android.content.SharedPreferences;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private static String baseUrl = "https://revolution-floyd-sunshine-wto.trycloudflare.com";
    private static Retrofit retrofit = null;
    private static boolean useSimulation = false; // default to false so server is used
    private static final ApiService mockService = new MockApiService();
    private static ApiService realService = null;

    public static synchronized void initialize(Context context) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences("smart_waste_prefs", Context.MODE_PRIVATE);
        useSimulation = prefs.getBoolean("use_simulation", false);
        String oldDefaultUrl = "https://meditation-syndicate-tap-expressed.trycloudflare.com";
        String newDefaultUrl = "https://revolution-floyd-sunshine-wto.trycloudflare.com";
        baseUrl = prefs.getString("api_url", newDefaultUrl);
        if (baseUrl.equals(oldDefaultUrl)) {
            baseUrl = newDefaultUrl;
            prefs.edit().putString("api_url", newDefaultUrl).apply();
        }
        buildRealService();
    }

    private static void buildRealService() {
        try {
            String url = baseUrl;
            if (!url.endsWith("/")) {
                url = url + "/";
            }
            
            // Register a custom deserializer for List<BinHistory> to handle both flat array and object wrapper formats.
            java.lang.reflect.Type binHistoryListType = new com.google.gson.reflect.TypeToken<java.util.List<com.example.smartwaste.data.model.BinHistory>>() {}.getType();
            com.google.gson.Gson gson = new com.google.gson.GsonBuilder()
                    .registerTypeAdapter(binHistoryListType, new com.google.gson.JsonDeserializer<java.util.List<com.example.smartwaste.data.model.BinHistory>>() {
                        @Override
                        public java.util.List<com.example.smartwaste.data.model.BinHistory> deserialize(
                                com.google.gson.JsonElement json,
                                java.lang.reflect.Type typeOfT,
                                com.google.gson.JsonDeserializationContext context) throws com.google.gson.JsonParseException {
                            
                            java.util.List<com.example.smartwaste.data.model.BinHistory> list = new java.util.ArrayList<>();
                            if (json.isJsonArray()) {
                                com.google.gson.JsonArray array = json.getAsJsonArray();
                                for (com.google.gson.JsonElement element : array) {
                                    com.example.smartwaste.data.model.BinHistory item = context.deserialize(element, com.example.smartwaste.data.model.BinHistory.class);
                                    list.add(item);
                                }
                            } else if (json.isJsonObject()) {
                                com.google.gson.JsonObject obj = json.getAsJsonObject();
                                if (obj.has("readings") && obj.get("readings").isJsonArray()) {
                                    com.google.gson.JsonArray array = obj.getAsJsonArray("readings");
                                    for (com.google.gson.JsonElement element : array) {
                                        com.example.smartwaste.data.model.BinHistory item = context.deserialize(element, com.example.smartwaste.data.model.BinHistory.class);
                                        list.add(item);
                                    }
                                }
                            }
                            return list;
                        }
                    })
                    .create();

            retrofit = new Retrofit.Builder()
                    .baseUrl(url)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();
            realService = retrofit.create(ApiService.class);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static synchronized ApiService getApiService() {
        if (useSimulation) {
            return mockService;
        }
        if (realService == null) {
            buildRealService();
        }
        return realService != null ? realService : mockService;
    }

    public static synchronized void updateBaseUrl(String newUrl) {
        if (newUrl != null && !newUrl.isEmpty() && !newUrl.equals(baseUrl)) {
            baseUrl = newUrl;
            buildRealService();
        }
    }

    public static synchronized void setUseSimulation(boolean sim) {
        useSimulation = sim;
    }

    public static boolean isSimulationActive() {
        return useSimulation;
    }

    public static String getBaseUrl() {
        return useSimulation ? "Offline Mock Mode" : baseUrl;
    }
}
