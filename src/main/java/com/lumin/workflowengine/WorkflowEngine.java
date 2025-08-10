package com.lumin.workflowengine;

import java.util.List;

import com.lumin.workflowengine.model.Task;
import com.lumin.workflowengine.service.WorkflowService;
import com.fasterxml.jackson.core.JsonProcessingException;
import java.util.logging.Logger;

public class WorkflowEngine {

    private static final Logger logger = Logger.getLogger(WorkflowEngine.class.getName());

    public static void main(String[] args) {

        WorkflowService workflowService = new WorkflowService();
        workflowService.addTask(new Task("Task1", List.of()));
        workflowService.addTask(new Task("Task2", List.of("Task1")));
        workflowService.addTask(new Task("Task3", List.of("Task1")));
        workflowService.addTask(new Task("Task4", List.of("Task2", "Task3")));

        workflowService.executeReadyTasks();
        workflowService.executeReadyTasks();
        workflowService.executeReadyTasks();

        workflowService.shutdownExecutor();

        try {
            String WSjson = workflowService.toJson();
            logger.info("\nSerialized WorkflowService:\n" + WSjson);

            WorkflowService restored = workflowService.fromJson(WSjson);
            logger.info("\nUnserialized WorkflowService:\n " + restored.getTasks());
        } catch (JsonProcessingException e) {
            e.printStackTrace();
        }
    }
}


