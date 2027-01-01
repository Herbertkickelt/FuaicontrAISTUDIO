package com.fullaicontr;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AgentTaskQueueTest {
    @Test
    public void enqueuesSortsByPriorityAndPersistsToJson() {
        List<AgentTaskQueue.TaskItem> queue = null;
        queue = AgentTaskQueue.enqueue(queue, "Low priority task", 1);
        queue = AgentTaskQueue.enqueue(queue, "Urgent task", 100);
        queue = AgentTaskQueue.enqueue(queue, "Normal task", 10);

        assertEquals(3, queue.size());
        assertEquals("Urgent task", queue.get(0).prompt);
        assertEquals("Normal task", queue.get(1).prompt);
        assertEquals("Low priority task", queue.get(2).prompt);

        String json = AgentTaskQueue.serializeList(queue);
        List<AgentTaskQueue.TaskItem> restored = AgentTaskQueue.parseList(json);
        assertEquals(3, restored.size());
        assertEquals("Urgent task", restored.get(0).prompt);
    }
}
