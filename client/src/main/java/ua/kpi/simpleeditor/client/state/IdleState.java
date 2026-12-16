package ua.kpi.simpleeditor.client.state;

public class IdleState implements ToolState {

    @Override
    public String getName() {
        return "Очікування";
    }

    @Override
    public String getHint() {
        return "Відкрийте зображення або створіть колаж";
    }
}