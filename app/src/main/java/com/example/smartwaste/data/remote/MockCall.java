package com.example.smartwaste.data.remote;

import okhttp3.Request;
import okio.Timeout;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.io.IOException;

public class MockCall<T> implements Call<T> {
    private final T data;

    public MockCall(T data) {
        this.data = data;
    }

    @Override
    public Response<T> execute() throws IOException {
        return Response.success(data);
    }

    @Override
    public void enqueue(Callback<T> callback) {
        callback.onResponse(this, Response.success(data));
    }

    @Override
    public boolean isExecuted() {
        return true;
    }

    @Override
    public void cancel() {}

    @Override
    public boolean isCanceled() {
        return false;
    }

    @Override
    public Call<T> clone() {
        return new MockCall<>(data);
    }

    @Override
    public Request request() {
        return new Request.Builder().url("http://localhost/").build();
    }

    @Override
    public Timeout timeout() {
        return Timeout.NONE;
    }
}
