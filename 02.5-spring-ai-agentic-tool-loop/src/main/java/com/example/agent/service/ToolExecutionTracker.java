
package com.example.agent.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class ToolExecutionTracker {

    private final ThreadLocal<List<String>> executedTools =
            new ThreadLocal<>();

    public void start() {
        executedTools.set(new ArrayList<>());
    }

    public void record(String toolName) {

        List<String> tools = executedTools.get();

        if (tools != null) {

            tools.add(toolName);

            System.out.println(
                    "Tool executed: " + toolName);

            System.out.println(
                    "Total tools executed so far: "
                            + tools.size());
        }
    }

    public int getCount() {

        List<String> tools = executedTools.get();

        return tools == null ? 0 : tools.size();
    }

    public List<String> getExecutedTools() {

        List<String> tools = executedTools.get();

        return tools == null
                ? List.of()
                : List.copyOf(tools);
    }

    public void clear() {
        executedTools.remove();
    }
}
