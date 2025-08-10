package com.lumin.workflowengine.service;

import com.lumin.workflowengine.model.Status;
import com.lumin.workflowengine.model.Task;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import java.util.*;
import java.util.stream.Collectors;

public class WorkflowService {

    private Map<String, Task> tasks;
    private static int roundCounter = 1;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private static final Logger logger = Logger.getLogger(WorkflowService.class.getName());

    public WorkflowService() {
        tasks = new HashMap<>();
    }

    public void addTask(Task task) {

        if (task.getName().isBlank()) {
            throw new IllegalArgumentException("Task name cannot be blank");
        }

        if (tasks.containsKey(task.getName())) {
            throw new IllegalArgumentException(String.format("Task with name %s already exists", task.getName()));
        }

        if (task.getDependencies().stream().anyMatch(dep -> dep.equals(task.getName()))) {
            throw new IllegalArgumentException(String.format("%s can not be its own dependency", task.getName()));
        }

        List<String> dependenciesNotExistingAsTasks = task.getDependencies().stream()
                .filter(dep -> !dep.isBlank())
                .filter(dep -> !tasks.containsKey(dep))
                .collect(Collectors.toList());

        if (!dependenciesNotExistingAsTasks.isEmpty()) {
            throw new IllegalArgumentException(String.format("For %s, the following dependencies need to be added as tasks before they can be dependencies: %s", task.getName(), String.join(", ", dependenciesNotExistingAsTasks)));
        }


        tasks.put(task.getName(), task);
    }

    public synchronized void updateStatus(String taskName, Status newStatus) {
        Task task = tasks.get(taskName);
        if (task.getStatus().equals(newStatus)) {
           logger.warning(String.format("\n%s already has a status of %s", task.getName(), task.getStatus()));
            return;
        }

        List<String> incompleteDependencies = tasks.get(task.getName()).getDependencies().stream()
                .filter(dep -> !tasks.get(dep).getStatus().equals(Status.COMPLETED)).toList();

        if (!incompleteDependencies.isEmpty()) {
            throw new IllegalArgumentException(String.format("Task %s cannot be set to %s due to it having the following incomplete dependencies: %s", task.getName(), newStatus, String.join(",", incompleteDependencies)));
        }

        task.setStatus(newStatus);
    }

    public List<Task> getReadyTasks() {
        return tasks.values().stream()
                .filter(task -> task.getStatus() == Status.PENDING &&
                        task.getDependencies().stream()
                                .allMatch(dep -> tasks.containsKey(dep) && tasks.get(dep).getStatus() == Status.COMPLETED))
                .collect(Collectors.toList());
    }

    public void executeReadyTasks() {
        logger.info(String.format("[ROUND %d] Executing ready tasks", roundCounter));

        List<Task> readyTasks = getReadyTasks();

        if (readyTasks.isEmpty()) {
            logger.info(String.format("[ROUND %d] No tasks are ready", roundCounter));
            return;
        }

        logger.info(String.format("[ROUND %d] Currently ready tasks: %s", roundCounter, readyTasks));

        List<Future<?>> futures = readyTasks.stream()
                .map(task -> executor.submit(() -> {
                    logger.info(String.format("[ROUND %d] Setting %s to IN_PROGRESS: ", roundCounter, task.getName()));
                    updateStatus(task.getName(), Status.IN_PROGRESS);

                    logger.info(String.format("[ROUND %d] Setting %s to COMPLETED: ", roundCounter, task.getName()));
                    updateStatus(task.getName(), Status.COMPLETED);
                }))
                .collect(Collectors.toList());

        futures.forEach(future -> {
            try {
                future.get();
            } catch (Exception e) {
                logger.warning(String.format("[ROUND %d] Error while waiting for all executor tasks to finish: %s",  roundCounter, e.getMessage()));
            }
        });

        logger.info(String.format("[ROUND %d] Finished executing ready tests", roundCounter));
        roundCounter++;
    }


    public void shutdownExecutor() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(3, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public String toJson() throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(tasks.values());
    }

    public static WorkflowService fromJson(String json) throws JsonProcessingException {
        ObjectMapper mapper = new ObjectMapper();
        Task[] taskArray = mapper.readValue(json, Task[].class);

        WorkflowService workflow = new WorkflowService();
        Arrays.stream(taskArray).forEach(task -> workflow.getTasks().put(task.getName(), task));
        return workflow;
    }

    public Map<String, Task> getTasks() {
        return tasks;
    }
}
