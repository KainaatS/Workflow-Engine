package com.lumin.service;

import static org.junit.jupiter.api.Assertions.*;

import com.lumin.workflowengine.model.Status;
import com.lumin.workflowengine.model.Task;
import com.lumin.workflowengine.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

public class WorkflowServiceTest {

    private WorkflowService workflowService;

    @BeforeEach
    void setup() {
        workflowService = new WorkflowService();
    }

    @Test
    void addTask_blankName_throwsException() {
        Task task = new Task("", List.of());
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            workflowService.addTask(task);
        });
        assertEquals("Task name cannot be blank", ex.getMessage());
    }

    @Test
    void addTask_duplicateName_throwsException() {
        workflowService.addTask(new Task("Task1", List.of()));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            workflowService.addTask(new Task("Task1", List.of()));
        });
        assertEquals("Task with name Task1 already exists", ex.getMessage());
    }

    @Test
    void addTask_taskIsOwnDependency_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            workflowService.addTask(new Task("Task1", List.of("Task1")));
        });
        assertEquals("Task1 can not be its own dependency", ex.getMessage());
    }

    @Test
    void addTask_taskAddingDependencyWhichIsNotTask_throwsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            workflowService.addTask(new Task("Task1", List.of("Task2")));
        });
        assertTrue( ex.getMessage().contains("the following dependencies need to be added "));
    }

    @Test
    void addTask_validTask_addsSuccessfully() {
        Task task = new Task("Task1", List.of(""));

        workflowService.addTask(task);

        assertTrue(workflowService.getTasks().containsKey("Task1"));
        assertEquals(task, workflowService.getTasks().get("Task1"));
    }

    @Test
    public void testGetReadyTasks_NoTasks_ReturnsEmptyList() {
        List<Task> ready = workflowService.getReadyTasks();
        assertTrue(ready.isEmpty(), "Ready tasks list should be empty");
    }

    @Test
    public void testGetReadyTasks_TaskWithNoDependencies_Pending_ReturnsTask() {
        Task task = new Task("Task1", List.of());
        workflowService.addTask(task);

        List<Task> readyTasks = workflowService.getReadyTasks();
        assertEquals(1, readyTasks.size());
        assertEquals("Task1", readyTasks.getFirst().getName());
    }

    @Test
    public void testGetReadyTasks_TaskWithIncompleteDependencies_NotReady() {
        Task task1 = new Task("Task1", List.of());
        Task task2 = new Task("Task2", List.of("Task1"));

        workflowService.addTask(task1);
        workflowService.addTask(task2);

        List<Task> ready = workflowService.getReadyTasks();
        assertTrue(ready.contains(task1), "Task1 should be ready");
        assertFalse(ready.contains(task2), "Task2 should not be in ready");
    }

    @Test
    public void testGetReadyTasks_TaskWithCompletedDependencies_Ready() {
        Task task1 = new Task("Task1", List.of());
        Task task2 = new Task("Task2", List.of("Task1"));

        workflowService.addTask(task1);
        workflowService.addTask(task2);

        workflowService.updateStatus("Task1", Status.COMPLETED);

        List<Task> ready = workflowService.getReadyTasks();
        assertFalse(ready.contains(task1), "Task1 should not be in ready tasks");
        assertTrue(ready.contains(task2), "Task2 should be ready");
    }

    @Test
    public void testGetReadyTasks_TaskNotPending_NotReady() {
        Task task = new Task("Task1", List.of());
        workflowService.addTask(task);

        workflowService.updateStatus("Task1", Status.IN_PROGRESS);

        List<Task> ready = workflowService.getReadyTasks();
        assertFalse(ready.contains(task), "IN_PROGRESS task should not be in ready");
    }

    @Test
    public void testUpdateStatus_TaskStatusUpdatedSuccessfully() {
        Task task = new Task("Task1", List.of());
        workflowService.addTask(task);

        workflowService.updateStatus("Task1", Status.IN_PROGRESS);
        assertEquals(Status.IN_PROGRESS, workflowService.getTasks().get("Task1").getStatus());

        workflowService.updateStatus("Task1", Status.COMPLETED);
        assertEquals(Status.COMPLETED, workflowService.getTasks().get("Task1").getStatus());
    }

    @Test
    public void testUpdateStatus_SameStatus_LogsWarningItDoesNotChange() {
        Task task = new Task("Task1", List.of());
        workflowService.addTask(task);

        workflowService.updateStatus("Task1", Status.PENDING);

        assertDoesNotThrow(() -> workflowService.updateStatus("Task1", Status.PENDING));
        assertEquals(Status.PENDING, workflowService.getTasks().get("Task1").getStatus());
    }

    @Test
    public void testUpdateStatus_IncompleteDependencies_ThrowsException() {
        Task task1 = new Task("Task1", List.of());
        Task task2 = new Task("Task2", List.of("Task1"));

        workflowService.addTask(task1);
        workflowService.addTask(task2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            workflowService.updateStatus("Task2", Status.COMPLETED);
        });

        assertTrue(exception.getMessage().contains("incomplete dependencies"));
    }

    @Test
    public void testUpdateStatus_TaskNotFound_NullPointerException() {
        assertThrows(NullPointerException.class, () -> {
            workflowService.updateStatus("NonExistentTask", Status.COMPLETED);
        });
    }
}
