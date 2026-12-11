package com.nitroboost.ui;

import com.nitroboost.core.MemoryCleaner;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.Group;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.Circle;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Tela inicial ("PAINEL DE CONTROLE"): grafico de linha de CPU/RAM em tempo
 * real, velocimetro de carga geral do sistema e o botao principal "ESCANEAR
 * SISTEMA".
 *
 * Leitura de hardware via OSHI acontece em uma {@link ScheduledExecutorService}
 * de fundo (nunca na JavaFX Application Thread), e cada atualizacao visual e
 * publicada de volta com {@link Platform#runLater} - exatamente o padrao
 * recomendado no guia de skills tecnicas do projeto para nao travar a UI.
 */
public class DashboardView extends BorderPane {

    private static final int POLL_INTERVAL_SECONDS = 2;
    private static final int MAX_HISTORY_POINTS = 30;
    private static final double CRITICAL_THRESHOLD_PERCENT = 90.0;

    private final SystemInfo systemInfo = new SystemInfo();
    private final HardwareAbstractionLayer hardware = systemInfo.getHardware();
    private final CentralProcessor processor = hardware.getProcessor();
    private final GlobalMemory memory = hardware.getMemory();

    private long[] previousCpuTicks = processor.getSystemCpuLoadTicks();
    private double secondsElapsed = 0;

    private final XYChart.Series<Number, Number> cpuSeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> ramSeries = new XYChart.Series<>();

    private final ProgressBar cpuBar = new ProgressBar(0);
    private final ProgressBar ramBar = new ProgressBar(0);
    private final Label cpuValueLabel = new Label("0%");
    private final Label ramValueLabel = new Label("0%");

    private final Arc gaugeArc;
    private final Label gaugeValueLabel;

    private final MemoryCleaner memoryCleaner;
    private final List<Button> cleanRamButtons = new ArrayList<>();
    private final Label cleanRamResultLabel = new Label("");
    private final ProgressIndicator cleanRamProgress = new ProgressIndicator();

    private ScheduledExecutorService poller;

    public DashboardView(AppContext context, Runnable onScanRequested) {
        this.memoryCleaner = context.memoryCleaner();
        cpuSeries.setName("CPU (%)");
        ramSeries.setName("RAM (%)");

        getStyleClass().add("carbon-bg-subtle");
        setPadding(new Insets(24));

        Label title = new Label("PAINEL DE CONTROLE");
        title.getStyleClass().add("title-hud");
        Label subtitle = new Label("Monitoramento em tempo real do sistema");
        subtitle.getStyleClass().add("text-secondary");
        VBox header = new VBox(4, title, subtitle);

        Button scanButton = new Button("⚡ ESCANEAR SISTEMA");
        scanButton.getStyleClass().add("btn-turbo");
        scanButton.setOnAction(e -> {
            if (onScanRequested != null) {
                onScanRequested.run();
            }
        });

        HBox headerBar = new HBox(header, spacer(), scanButton);
        headerBar.setAlignment(Pos.CENTER_LEFT);

        var gauge = buildGauge();
        this.gaugeArc = gauge.arc();
        this.gaugeValueLabel = gauge.valueLabel();

        VBox metricsBox = buildMetricsBox();

        HBox topContent = new HBox(28, gauge.pane(), metricsBox);
        topContent.setAlignment(Pos.CENTER_LEFT);
        topContent.setPadding(new Insets(24, 0, 24, 0));

        LineChart<Number, Number> chart = buildChart();

        VBox memoryCleanupSection = buildMemoryCleanupSection();

        VBox center = new VBox(12, headerBar, topContent, memoryCleanupSection, chart);
        VBox.setVgrow(chart, Priority.ALWAYS);
        setCenter(center);

        startPolling();
    }

    /**
     * Secao de limpeza pontual de RAM (Fase 10 Parte 1, estilo RAMMap). Diferente de toda outra
     * acao do NITRO BOOST, esta e uma acao "limpar agora" sem estado a reverter - por isso NAO
     * abre o modal de detalhes nem passa por bloqueio/backup, apenas um aviso de confirmacao e um
     * resultado antes/depois. Deliberadamente ausente do modulo de Diagnostico (Fase 9): nao e uma
     * configuracao a corrigir, e uma ferramenta manual que o usuario aciona quando quiser.
     */
    private VBox buildMemoryCleanupSection() {
        Label title = new Label("LIMPEZA DE RAM (ESTILO RAMMAP)");
        title.getStyleClass().add("subtitle-hud");

        Label description = new Label("Os mesmos comandos do menu \"Empty\" do RAMMap: liberam memoria em cache que o "
                + "Windows guarda por precaucao, sem apagar nenhum arquivo ou configuracao - acoes pontuais, sem "
                + "historico para reverter. O resultado mostra a RAM realmente livre (o \"Free\" do RAMMap).");
        description.getStyleClass().add("text-secondary");
        description.setWrapText(true);

        Button preGameButton = cleanRamButton("🎮 MODO PRÉ-JOGO", "Modo Pré-Jogo",
                "Libera o máximo de RAM antes de abrir um jogo: esvazia os Working Sets, grava e libera a "
                        + "Modified Page List e por fim esvazia a Standby List, nessa ordem.",
                memoryCleaner::preGameCleanup);
        preGameButton.setStyle("-fx-font-size: 16px; -fx-padding: 10 28;");

        // Nome do comando (2o argumento) fica como no menu "Empty" do RAMMap, para quem compara os dois.
        HBox buttonRow = new HBox(8,
                cleanRamButton("🧹 ESVAZIAR STANDBY", "Empty Standby List",
                        "Libera o cache de arquivos (standby list) que o Windows guarda por precaução.",
                        memoryCleaner::purgeStandbyList),
                cleanRamButton("ESVAZIAR WORKING SETS", "Empty Working Sets",
                        "Força todos os processos a devolver a memória física que não estão usando agora. "
                                + "Essa memória vai para o cache (Standby/Modified), não para a RAM livre.",
                        memoryCleaner::emptyWorkingSets),
                cleanRamButton("ESVAZIAR MODIFIED", "Empty Modified Page List",
                        "Grava em disco as páginas modificadas pendentes. Elas passam para o cache (Standby), "
                                + "não para a RAM livre.",
                        memoryCleaner::flushModifiedPageList),
                cleanRamButton("ESVAZIAR STANDBY (PRIORIDADE 0)", "Empty Priority 0 Standby List",
                        "Libera só a parte de prioridade mais baixa do cache (a menos usada).",
                        memoryCleaner::purgeLowPriorityStandbyList));

        cleanRamResultLabel.getStyleClass().add("text-secondary");

        // Indicador indeterminado (Fase 12 Parte C): operacao e rapida, mas sem isso o clique
        // parece "nao fez nada" por um instante enquanto a chamada nativa roda em segundo plano.
        cleanRamProgress.setPrefSize(18, 18);
        cleanRamProgress.setVisible(false);
        cleanRamProgress.setManaged(false);

        cleanRamResultLabel.setWrapText(true);
        HBox resultRow = new HBox(16, cleanRamProgress, cleanRamResultLabel);
        resultRow.setAlignment(Pos.CENTER_LEFT);

        Label advanced = new Label("Comandos individuais (opcionais: o Modo Pré-Jogo já roda Working Sets, "
                + "Modified e Standby, nessa ordem):");
        advanced.setWrapText(true);
        advanced.getStyleClass().add("text-secondary");

        VBox box = new VBox(6, title, description, preGameButton, advanced, buttonRow, resultRow);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(16));
        return box;
    }

    private Button cleanRamButton(String text, String commandName, String explanation,
                                  Supplier<MemoryCleaner.MemoryCleanupResult> command) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-turbo");
        button.setOnAction(e -> onCleanRamClicked(commandName, explanation, command));
        cleanRamButtons.add(button);
        return button;
    }

    private void onCleanRamClicked(String commandName, String explanation,
                                   Supplier<MemoryCleaner.MemoryCleanupResult> command) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Limpar RAM - " + commandName);
        confirm.setHeaderText("Rodar \"" + commandName + "\" agora?");
        confirm.setContentText(explanation + " É seguro, mas o ganho é temporário e pode causar uma pequena "
                + "lentidão momentânea logo depois, enquanto o Windows relê do disco o que foi descartado.");
        if (confirm.showAndWait().filter(b -> b == ButtonType.OK).isEmpty()) {
            return;
        }

        cleanRamButtons.forEach(b -> b.setDisable(true));
        cleanRamProgress.setVisible(true);
        cleanRamProgress.setManaged(true);
        cleanRamResultLabel.getStyleClass().removeAll("text-danger", "text-success");
        cleanRamResultLabel.setText("Limpando...");

        // Chamada nativa (JNA -> NtSetSystemInformation) pode levar um instante e nunca deve
        // rodar na JavaFX Application Thread - mesmo padrao ja usado em ScanResultsView/ItemDetailView.
        Thread thread = new Thread(() -> {
            long freeBefore = MemoryCleaner.freeMemoryBytes(); // nunca lanca: -1 em falha
            MemoryCleaner.MemoryCleanupResult attempt;
            try {
                attempt = command.get();
            } catch (Throwable t) {
                // Sem isto os botoes ficariam desabilitados para sempre se o comando lancasse.
                attempt = new MemoryCleaner.MemoryCleanupResult(false, "Erro inesperado ao limpar a RAM: " + t);
            }
            MemoryCleaner.MemoryCleanupResult result = attempt;
            long freeAfter = MemoryCleaner.freeMemoryBytes();
            Platform.runLater(() -> showCleanRamResult(commandName, result, freeBefore, freeAfter));
        }, "nitroboost-memory-cleanup");
        thread.setDaemon(true);
        thread.start();
    }

    private void showCleanRamResult(String commandName, MemoryCleaner.MemoryCleanupResult result,
                                    long freeBefore, long freeAfter) {
        cleanRamButtons.forEach(b -> b.setDisable(false));
        cleanRamProgress.setVisible(false);
        cleanRamProgress.setManaged(false);
        cleanRamResultLabel.getStyleClass().removeAll("text-danger", "text-success");
        double beforeMb = freeBefore / 1024.0 / 1024.0;
        double afterMb = freeAfter / 1024.0 / 1024.0;
        if (!result.success()) {
            cleanRamResultLabel.getStyleClass().add("text-danger");
            cleanRamResultLabel.setText("Falha: " + result.message());
        } else if (freeBefore < 0 || freeAfter < 0) {
            cleanRamResultLabel.getStyleClass().add("text-success");
            cleanRamResultLabel.setText("Limpeza feita. " + result.message()
                    + " Só não foi possível ler a RAM livre para mostrar o antes/depois.");
        } else if (afterMb - beforeMb < 1) {
            // Verde aqui pareceria que a limpeza "piorou" a RAM: fica no estilo neutro, com o motivo.
            // Working Sets/Modified mandam a memoria para o cache (Standby), nao para a lista livre.
            boolean movesToCache = commandName.equals("Empty Working Sets")
                    || commandName.equals("Empty Modified Page List");
            String why = movesToCache
                    ? "A RAM livre não subiu: a memória foi para o cache (Standby). Para liberar de vez, "
                            + "use o Modo Pré-Jogo ou Esvaziar Standby."
                    : "A RAM livre não subiu: o cache já estava quase vazio, ou outro programa usou a memória "
                            + "liberada logo em seguida.";
            cleanRamResultLabel.setText(String.format("RAM livre: %.0f MB -> %.0f MB (%+.0f MB). %s %s",
                    beforeMb, afterMb, afterMb - beforeMb, result.message(), why));
        } else {
            cleanRamResultLabel.getStyleClass().add("text-success");
            cleanRamResultLabel.setText(String.format("RAM livre: %.0f MB -> %.0f MB (%+.0f MB). %s",
                    beforeMb, afterMb, afterMb - beforeMb, result.message()));
        }
    }

    private HBox spacer() {
        HBox box = new HBox();
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private record Gauge(StackPane pane, Arc arc, Label valueLabel) {
    }

    private Gauge buildGauge() {
        double radius = 80;
        Circle track = new Circle(radius);
        track.setFill(Color.TRANSPARENT);
        track.getStyleClass().add("gauge-track");

        Arc arc = new Arc(0, 0, radius, radius, 90, 0);
        arc.setType(ArcType.OPEN);
        arc.setFill(Color.TRANSPARENT);
        arc.setStroke(Color.web(Theme.COLOR_TECH_GREEN));
        arc.getStyleClass().add("gauge-arc");

        Label valueLabel = new Label("0%");
        valueLabel.getStyleClass().add("gauge-value");
        Label captionLabel = new Label("CARGA DO SISTEMA");
        captionLabel.getStyleClass().add("gauge-caption");
        VBox textBox = new VBox(2, valueLabel, captionLabel);
        textBox.setAlignment(Pos.CENTER);

        // Agrupa track+arc num Group (nao um StackPane) para que o arco parcial
        // nao seja recentralizado pelo proprio bounding box a cada atualizacao
        // de angulo - o Group herda os bounds fixos e simetricos do Circle
        // completo, entao o centro nunca se desloca conforme a carga muda.
        StackPane pane = new StackPane(new Group(track, arc), textBox);
        pane.getStyleClass().add("gauge-pane");
        pane.setPrefSize(radius * 2 + 24, radius * 2 + 24);
        return new Gauge(pane, arc, valueLabel);
    }

    private VBox buildMetricsBox() {
        cpuBar.getStyleClass().add("progress-rpm");
        ramBar.getStyleClass().add("progress-rpm");
        cpuBar.setPrefWidth(320);
        ramBar.setPrefWidth(320);

        Label cpuCaption = new Label("USO DE CPU");
        cpuCaption.getStyleClass().add("subtitle-hud");
        Label ramCaption = new Label("USO DE RAM");
        ramCaption.getStyleClass().add("subtitle-hud");

        HBox cpuRow = new HBox(10, cpuBar, cpuValueLabel);
        cpuRow.setAlignment(Pos.CENTER_LEFT);
        HBox ramRow = new HBox(10, ramBar, ramValueLabel);
        ramRow.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(6, cpuCaption, cpuRow, ramCaption, ramRow);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private LineChart<Number, Number> buildChart() {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Tempo (s)");
        xAxis.setForceZeroInRange(false);
        NumberAxis yAxis = new NumberAxis(0, 100, 10);
        yAxis.setLabel("Uso (%)");

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("CPU e RAM em tempo real");
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.getData().addAll(cpuSeries, ramSeries);
        return chart;
    }

    /**
     * Inicia a leitura periodica de hardware em uma thread de fundo dedicada
     * (daemon, para nao impedir o encerramento da aplicacao). Cada execucao
     * e protegida por try/catch: uma falha pontual de leitura via OSHI nunca
     * deve interromper as proximas execucoes agendadas (regra de ouro do
     * projeto + comportamento conhecido de ScheduledExecutorService, que
     * para de reagendar silenciosamente se uma excecao escapar).
     */
    private void startPolling() {
        poller = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "nitroboost-dashboard-poller");
            t.setDaemon(true);
            return t;
        });
        poller.scheduleAtFixedRate(this::pollHardwareSafely, 0, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    private void pollHardwareSafely() {
        try {
            double cpuLoad = processor.getSystemCpuLoadBetweenTicks(previousCpuTicks) * 100.0;
            previousCpuTicks = processor.getSystemCpuLoadTicks();

            long total = memory.getTotal();
            long available = memory.getAvailable();
            double ramLoad = total > 0 ? ((total - available) * 100.0) / total : 0.0;

            Platform.runLater(() -> updateUi(cpuLoad, ramLoad));
        } catch (Exception e) {
            System.err.println("[NITRO BOOST] Erro ao ler hardware via OSHI para o dashboard: " + e.getMessage());
        }
    }

    private void updateUi(double cpuPercent, double ramPercent) {
        cpuPercent = clamp(cpuPercent);
        ramPercent = clamp(ramPercent);

        cpuBar.setProgress(cpuPercent / 100.0);
        ramBar.setProgress(ramPercent / 100.0);
        cpuValueLabel.setText(String.format("%.0f%%", cpuPercent));
        ramValueLabel.setText(String.format("%.0f%%", ramPercent));
        setCritical(cpuBar, cpuPercent);
        setCritical(ramBar, ramPercent);

        double overall = (cpuPercent + ramPercent) / 2.0;
        gaugeArc.setLength(-3.6 * overall);
        gaugeValueLabel.setText(String.format("%.0f%%", overall));
        gaugeArc.setStroke(Color.web(overall >= CRITICAL_THRESHOLD_PERCENT ? Theme.COLOR_RED : Theme.COLOR_NEON_GREEN));

        cpuSeries.getData().add(new XYChart.Data<>(secondsElapsed, cpuPercent));
        ramSeries.getData().add(new XYChart.Data<>(secondsElapsed, ramPercent));
        if (cpuSeries.getData().size() > MAX_HISTORY_POINTS) {
            cpuSeries.getData().remove(0);
        }
        if (ramSeries.getData().size() > MAX_HISTORY_POINTS) {
            ramSeries.getData().remove(0);
        }
        secondsElapsed += POLL_INTERVAL_SECONDS;
    }

    private void setCritical(ProgressBar bar, double percent) {
        if (percent >= CRITICAL_THRESHOLD_PERCENT) {
            if (!bar.getStyleClass().contains("progress-critical")) {
                bar.getStyleClass().add("progress-critical");
            }
        } else {
            bar.getStyleClass().remove("progress-critical");
        }
    }

    private double clamp(double value) {
        if (Double.isNaN(value)) {
            return 0;
        }
        return Math.max(0, Math.min(100, value));
    }

    /** Para a leitura periodica de hardware - deve ser chamado ao fechar a aplicacao. */
    public void shutdown() {
        if (poller != null) {
            poller.shutdownNow();
        }
    }
}
