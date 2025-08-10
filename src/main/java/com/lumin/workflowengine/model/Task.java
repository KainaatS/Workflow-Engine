package com.lumin.workflowengine.model;

import java.util.ArrayList;
import java.util.List;

public class Task {

    private String name;
    private Status status;
    private List<String> dependencies;

    public Task() {
    }

    public Task(String name, List<String> dependencies) {
        this.name = name != null ? name : "";
        this.status = Status.PENDING;
        this.dependencies = dependencies != null ? dependencies : new ArrayList<>();
    }

    @Override
    public String toString() {
        return String.format("[%s || %s] %s ", name, status, dependencies);
    }

    public String getName() {
        return name;
    }

    public Status getStatus() {
        return status;
    }

    public List<String> getDependencies() {
        return dependencies;
    }

    public void setStatus(Status status) {
        this.status = status;
    }
}
