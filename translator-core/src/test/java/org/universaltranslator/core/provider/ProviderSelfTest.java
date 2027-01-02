package org.universaltranslator.core.provider;

import org.universaltranslator.core.OfflineModel;
import org.universaltranslator.core.TranslationProvider;
import org.universaltranslator.core.TranslationProviderCatalog;
import org.universaltranslator.core.TranslationPrompt;
import org.universaltranslator.core.TranslationQuality;
import org.universaltranslator.core.TranslationRequest;
import org.universaltranslator.core.TranslationStreamListener;
import org.universaltranslator.core.TextKind;
import org.universaltranslator.core.net.CryptoSupport;
import org.universaltranslator.core.net.HttpJsonClient;
import org.universaltranslator.core.net.JsonStrings;
import org.universaltranslator.core.net.ServerSentEvents;
import org.universaltranslator.core.net.TranslationEndpointUnavailableException;
import org.universaltranslator.core.net.VolcengineV4Signer;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Writer;
import java.net.InetAddress;
import java.net.ConnectException;
import java.net.URI;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** Dependency-free provider/config contract checks with no live credentials or network traffic. */
public final class ProviderSelfTest {
    public static void main(String[] args) throws Exception {
        parsesNestedProviderResponses();
        computesKnownHashes();
        truncatesYoudaoSignaturesByCodePoint();
        expandsCustomTemplatesSafely();
        rejectsUnsafeCustomHeaders();
        rejectsUnsignedProviderPaths();
        sendsCustomRequestsAndRetriesTransientFailures();
        reportsRefusedLocalServicesWithoutRetrying();
        createsEveryConfiguredProviderWithoutNetworkTraffic();
        namesTheFieldsEveryProviderReads();
        createsTheServicesThePlayerAdds();
        completesTheAddressesOfRelays();
        managesTheOfflineModelsOnDisk();
        measuresTheSpeedOfADownload();
        cyclesTheCompleteProviderCatalog();
        keepsLlmEditorCredentialsProviderSpecific();
        doesNotLeakVolcengineSecretsIntoHeaders();
        parsesBaiduMultiLineTransResult();
        parsesOpenAiResponseWithReasoningContent();
        parsesOpenAiModelCatalog();
        reportsNonJsonModelCatalogBodies();
        explainsNonJsonBodies();
        probesTheConfiguredChatEndpoint();
        normalizesBaseUrlEndpoints();
        reportsProviderErrorsFromContentlessResponses();
        retriesReasoningOnlyResponsesWithFullBudget();
        batchesNearbyTextsIntoOneRequest();
        parsesJsonBatchReplies();
        batchesMultiLineTextsWithJsonEscapes();
        retriesOnlyTheLinesTheBatchMissed();
        asksForAJsonObjectAndStopsAskingWhenRefused();
        streamsOpenAiResponsesAsTheyArrive();
        publishesPreviewsAtTheDocumentedSteps();
        streamsClaudeResponsesAsTheyArrive();
        streamsGeminiResponsesAsTheyArrive();
        fallsBackWhenTheEndpointCannotStream();
        upgradesTheBudgetWhenAStreamCarriesOnlyReasoning();
        skipsStreamingWhenThereIsNoListener();
        readsServerSentEventFramingEdgeCases();
        derivesModelCatalogEndpoint();
        fetchesModelCatalogWithGet();
        keepsTheStandardPromptCharacterForCharacter();
        separatesTheQualityModes();
        changesOnlyThePromptWhenTheQualityModeChanges();
        appliesTheQualityModeToTheBatchPrompt();
        describesTheJsonBatchProtocolInEveryQualityMode();
        declaresTheJsonOutputModeOfEachProvider();
        roundTripsTheQualitySetting();
        keepsThePromptKeysTheCallerWritesOnPurpose();
        replacesTheBuiltInPromptWithACustomOne();
        expandsTheSupportedPlaceholders();
        acceptsEditorNewlineEscapes();
        sendsAndPersistsTheCustomPrompt();
        translatesThroughDeepL();
        translatesThroughGeminiAndFallsBackFromANonStreamingAnswer();
        translatesThroughClaude();
        translatesThroughAzureOpenAi();
        dispatchesTheConnectionTestPerProtocol();
        createsEveryNativeProviderFromTheConfiguration();
        clampsTheThroughputSettings();
        keepsTheCacheKeyIndependentOfTheThroughputSettings();
        doesNotBatchWhenTheBatchSizeIsOne();
        skipsTheCollectionWaitWhenTheWindowIsZero();
        System.out.println("ProviderSelfTest: all checks passed");
    }

    private static void parsesOpenAiModelCatalog() {
        String openAi = "{\"object\":\"list\",\"data\":["
                + "{\"id\":\"deepseek-reasoner\",\"object\":\"model\"},"
                + "{\"id\":\"deepseek-chat\",\"object\":\"model\"},"
                + "{\"id\":\"deepseek-chat\",\"object\":\"model\"}]}";
        assertEquals(Arrays.asList("deepseek-chat", "deepseek-reasoner"),
                OpenAiModelCatalog.parse(openAi));
        assertEquals(Arrays.asList("llama3:latest", "qwen2.5:7b"),
                OpenAiModelCatalog.parse("{\"models\":[{\"name\":\"qwen2.5:7b\"},{\"name\":\"llama3:latest\"}]}"));
        assertEquals(Arrays.asList("a", "b"), OpenAiModelCatalog.parse("[\"b\",\"a\",\"b\"]"));
        assertEquals(Collections.singletonList("glm-4"), OpenAiModelCatalog.parse("{\"id\":\" glm-4 \"}"));
        assertEquals(Collections.emptyList(), OpenAiModelCatalog.parse("not json"));
        assertEquals(Collections.emptyList(), OpenAiModelCatalog.parse(""));
        assertEquals(Collections.emptyList(), OpenAiModelCatalog.parse("{\"data\":[]}"));

        StringBuilder oversized = new StringBuilder("{\"data\":[");
        for (int index = 0; index < OpenAiModelCatalog.MAXIMUM_MODELS + 20; index++) {
            if (index > 0) {
                oversized.append(',');
            }
            oversized.append("{\"id\":\"model-").append(index).append("\"}");
        }
        oversized.append("]}");
        assertEquals(OpenAiModelCatalog.MAXIMUM_MODELS, OpenAiModelCatalog.parse(oversized.toString()).size());
    }

    private static void reportsNonJsonModelCatalogBodies() {
        // A 2xx body that is not JSON must not be reported as a working endpoint: the settings
        // screen would otherwise call an HTML error page a successful connection.
        assertFalse(OpenAiModelCatalog.readCatalog("<!DOCTYPE html><html>502").jsonBody());
        assertFalse(OpenAiModelCatalog.readCatalog("not json").jsonBody());
        assertFalse(OpenAiModelCatalog.readCatalog("").jsonBody());
        assertFalse(OpenAiModelCatalog.readCatalog(null).jsonBody());
        assertEquals(Collections.emptyList(), OpenAiModelCatalog.readCatalog("<!DOCTYPE html>").models());
        assertTrue(OpenAiModelCatalog.readCatalog("{\"data\":[]}").jsonBody());
        assertEquals(Collections.emptyList(), OpenAiModelCatalog.readCatalog("{\"data\":[]}").models());
        assertTrue(OpenAiModelCatalog.readCatalog("{\"data\":[{\"id\":\"a\"}]}").jsonBody());
        assertEquals(Collections.singletonList("a"),
                OpenAiModelCatalog.readCatalog("{\"data\":[{\"id\":\"a\"}]}").models());
    }

    private static void explainsNonJsonBodies() {
        try {
            JsonStrings.parse("<!DOCTYPE html>");
            throw new AssertionError("Expected a JSON parse failure");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("<!DOCTYPE html>"));
        }
    }

    private static void derivesModelCatalogEndpoint() {
        assertEquals("https://api.deepseek.com/v1/models",
                OpenAiModelCatalog.modelsEndpoint("https://api.deepseek.com/v1"));
        assertEquals("https://api.deepseek.com/v1/models",
                OpenAiModelCatalog.modelsEndpoint("https://api.deepseek.com/v1/chat/completions"));
        assertEquals("https://api.deepseek.com/v1/models",
                OpenAiModelCatalog.modelsEndpoint("https://api.deepseek.com/v1/"));
        assertEquals("https://api.deepseek.com/v1/models",
                OpenAiModelCatalog.modelsEndpoint("https://api.deepseek.com/v1/models"));
        assertEquals("https://api.deepseek.com/v1/models?tenant=acme",
                OpenAiModelCatalog.modelsEndpoint("https://api.deepseek.com/v1/chat/completions?tenant=acme"));
        assertEquals("http://127.0.0.1:8080/v1/models",
                OpenAiModelCatalog.modelsEndpoint("http://127.0.0.1:8080/v1/chat/completions"));
        assertThrows(() -> OpenAiModelCatalog.modelsEndpoint("http://api.example.com/v1"));
        assertThrows(() -> OpenAiModelCatalog.modelsEndpoint(""));
    }

    private static void fetchesModelCatalogWithGet() throws Exception {
        ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> requestLine = new AtomicReference<String>();
        AtomicReference<String> authorization = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                InputStream input = socket.getInputStream();
                requestLine.set(readAsciiLine(input));
                Map<String, String> headers = new LinkedHashMap<String, String>();
                String line;
                while (!(line = readAsciiLine(input)).isEmpty()) {
                    int colon = line.indexOf(':');
                    if (colon > 0) {
                        headers.put(line.substring(0, colon).trim().toLowerCase(java.util.Locale.ROOT),
                                line.substring(colon + 1).trim());
                    }
                }
                authorization.set(headers.get("authorization"));
                writeResponse(socket.getOutputStream(), 200,
                        "{\"object\":\"list\",\"data\":[{\"id\":\"deepseek-chat\"}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-model-catalog");
        thread.setDaemon(true);
        thread.start();
        try {
            List<String> models = OpenAiModelCatalog.fetch(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions", "local-secret");
            assertEquals(Collections.singletonList("deepseek-chat"), models);
            assertEquals("GET /v1/models HTTP/1.1", requestLine.get());
            assertEquals("Bearer local-secret", authorization.get());
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local model catalog test server failed", serverFailure.get());
        }
    }

    private static void probesTheConfiguredChatEndpoint() throws Exception {
        ServerSocket server = new ServerSocket(0, 3, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> requestLine = new AtomicReference<String>();
        AtomicReference<String> requestBody = new AtomicReference<String>();
        AtomicReference<String> authorization = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 3; index++) {
                    serveProbeRequest(server, index, requestLine, requestBody, authorization);
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-probe");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "local-secret", "probe-model", "openai-compatible");
            assertTrue(provider.probe().contains("\"choices\""));
            assertEquals("POST /v1/chat/completions HTTP/1.1", requestLine.get());
            assertEquals("Bearer local-secret", authorization.get());
            assertTrue(requestBody.get().contains("\"model\":\"probe-model\""));
            assertTrue(requestBody.get().contains("\"max_tokens\":1"));
            assertTrue(requestBody.get().contains("\"stream\":false"));
            assertThrows(provider::probe);
            assertThrows(provider::probe);
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local probe test server failed", serverFailure.get());
        }
    }

    /**
     * Serves one request of the connection-test scenario and returns what the client sent.
     *
     * <p>The three answers are the three shapes a probe has to tell apart: a healthy reply, a
     * relay's own error object behind HTTP 200, and a gateway's HTML page.
     */
    private static void serveProbeRequest(ServerSocket server, int index,
            AtomicReference<String> requestLine, AtomicReference<String> requestBody,
            AtomicReference<String> authorization) throws IOException {
        try (Socket socket = server.accept()) {
            HttpRequest request = readRequest(socket.getInputStream(),
                    "POST /v1/chat/completions HTTP/1.");
            // Record what the client sent before answering: the client is unblocked by the
            // response, so anything set afterwards races with the assertions in the caller.
            requestLine.set(request.requestLine);
            requestBody.set(request.body);
            authorization.set(request.headers.get("authorization"));
            String response;
            if (index == 0) {
                response = "{\"choices\":[{\"message\":{\"content\":\"ping\"}}]}";
            } else if (index == 1) {
                // A relay's own error object behind HTTP 200 must not look healthy.
                response = "{\"error\":{\"message\":\"Insufficient Balance\"}}";
            } else {
                response = "<!DOCTYPE html><html>gateway</html>";
            }
            writeResponse(socket.getOutputStream(), 200, response);
        }
    }

    private static void normalizesBaseUrlEndpoints() {
        // A relay's advertised API address is https://host/v1; the chat path is implied.
        assertEquals("https://relay.example/v1/chat/completions",
                OpenAiChatTranslationProvider.normalizeEndpoint("https://relay.example/v1"));
        assertEquals("https://relay.example/v1/chat/completions",
                OpenAiChatTranslationProvider.normalizeEndpoint("https://relay.example/v1/"));
        assertEquals("https://relay.example/v1/chat/completions",
                OpenAiChatTranslationProvider.normalizeEndpoint(" https://relay.example/v1 "));
        // Everything else passes through untouched.
        assertEquals("https://api.deepseek.com/chat/completions",
                OpenAiChatTranslationProvider.normalizeEndpoint("https://api.deepseek.com/chat/completions"));
        assertEquals("https://azure.example/openai/deployments/d/chat/completions?api-version=2024-10-21",
                OpenAiChatTranslationProvider.normalizeEndpoint(
                        "https://azure.example/openai/deployments/d/chat/completions?api-version=2024-10-21"));
        assertEquals("http://127.0.0.1:8080/v1/chat/completions",
                OpenAiChatTranslationProvider.normalizeEndpoint("http://127.0.0.1:8080/v1/chat/completions"));
    }

    private static void reportsProviderErrorsFromContentlessResponses() {
        // A relay that answers 200 with its own error object must say so, not "no content".
        assertTrue(OpenAiChatTranslationProvider.describeMissingContent(
                "{\"error\":{\"message\":\"Insufficient Balance\",\"type\":\"unknown_error\"}}")
                .contains("Insufficient Balance"));
        assertTrue(OpenAiChatTranslationProvider.describeMissingContent(
                "{\"message\":\"model deepseek-v4.1-flash not found\"}")
                .contains("model deepseek-v4.1-flash not found"));
        assertTrue(OpenAiChatTranslationProvider.describeMissingContent("{\"unexpected\":true}")
                .contains("did not contain translated content"));
        assertTrue(OpenAiChatTranslationProvider.describeMissingContent("<!DOCTYPE html>")
                .contains("<!DOCTYPE html>"));
        assertTrue(OpenAiChatTranslationProvider.describeMissingContent(
                "{\"choices\":[{\"message\":{\"content\":\"\",\"reasoning_content\":\"thinking\"}}]}")
                .contains("reasoning content"));
    }

    private static void retriesReasoningOnlyResponsesWithFullBudget() throws Exception {
        ServerSocket server = new ServerSocket(0, 3, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> firstBody = new AtomicReference<String>();
        AtomicReference<String> secondBody = new AtomicReference<String>();
        AtomicReference<String> thirdBody = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 3; index++) {
                    try (Socket socket = server.accept()) {
                        HttpRequest request = readRequest(socket.getInputStream(),
                                "POST /v1/chat/completions HTTP/1.");
                        if (index == 0) {
                            firstBody.set(request.body);
                        } else if (index == 1) {
                            secondBody.set(request.body);
                        } else {
                            thirdBody.set(request.body);
                        }
                        writeResponse(socket.getOutputStream(), 200, index == 0
                                ? "{\"choices\":[{\"message\":{\"content\":\"\","
                                        + "\"reasoning_content\":\"thinking\"}}]}"
                                : "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-reasoning-retry");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "reasoner", "openai-compatible");
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            // A short input still gets the reasoning floor, and the retry spends the larger budget
            // a thinking model needs before it can reach its answer.
            assertTrue(firstBody.get().contains("\"max_tokens\":512"));
            assertTrue(secondBody.get().contains("\"max_tokens\":16384"));
            // The endpoint is known to reason now, so the next line starts at that budget instead
            // of paying for the same discovery round trip again. One request, not two.
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Welcome back", "auto", "zh-TW", TextKind.CHAT)));
            assertTrue(thirdBody.get().contains("\"max_tokens\":16384"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local reasoning retry test server failed", serverFailure.get());
        }
    }

    /**
     * Two single-line texts requested at the same time must travel in one request and each caller
     * must receive the translation belonging to its own line.
     */
    private static void batchesNearbyTextsIntoOneRequest() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Integer> requests = new AtomicReference<Integer>(Integer.valueOf(0));
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                HttpRequest request = readRequest(socket.getInputStream(),
                        "POST /v1/chat/completions HTTP/1.");
                body.set(request.body);
                requests.set(Integer.valueOf(requests.get().intValue() + 1));
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":\"1. 你好\\n2. 歡迎回來\"}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-batch");
        serverThread.setDaemon(true);
        serverThread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-model", "openai-compatible");
            // Widen the window so the test measures the batching, not the scheduler.
            provider.setBatchWindowMillis(300L);
            AtomicReference<String> first = new AtomicReference<String>();
            AtomicReference<String> second = new AtomicReference<String>();
            AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
            Thread one = new Thread(() -> {
                try {
                    first.set(provider.translate(new TranslationRequest(
                            "Hello", "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-batch-one");
            Thread two = new Thread(() -> {
                try {
                    second.set(provider.translate(new TranslationRequest(
                            "Welcome back", "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-batch-two");
            one.setDaemon(true);
            two.setDaemon(true);
            one.start();
            two.start();
            one.join(5000);
            two.join(5000);
            if (failure.get() != null) {
                throw new AssertionError("Batched translation failed", failure.get());
            }
            // The two texts reach the batch in whichever order the scheduler runs them, so which
            // reply line belongs to which caller is not fixed (the comment below says as much).
            // Assert the pair plus the single batched request instead of a fixed mapping.
            List<String> got = Arrays.asList(first.get(), second.get());
            assertTrue(got.contains("你好"));
            assertTrue(got.contains("歡迎回來"));
            assertEquals(1, requests.get().intValue());
            // The request is one JSON object keyed by line number, so the order of the entries
            // follows the order in which the two threads reached the batch.
            String user = JsonStrings.readStringPath(body.get(), "messages[1].content");
            assertTrue(user.startsWith("{") && user.endsWith("}"));
            assertTrue(user.contains("\"Hello\""));
            assertTrue(user.contains("\"Welcome back\""));
            assertTrue(user.contains("\"1\":") && user.contains("\"2\":"));
            assertTrue(body.get().contains("\"response_format\":{\"type\":\"json_object\"}"));
        } finally {
            server.close();
            serverThread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local batch test server failed", serverFailure.get());
        }
    }

    /**
     * The batch reply is a JSON object keyed by input line number. That is what stops a translation
     * beginning with a number, or one containing a line break, from being read as another entry — the
     * two ways the numbered list used to hand back the wrong line.
     */
    private static void parsesJsonBatchReplies() {
        List<String> parsed = OpenAiChatTranslationProvider.parseJsonBatch(
                "{\"1\": \"3 apples\", \"2\": \"line one\\nline two\\n\\\"quoted\\\" C:\\\\path\"}", 2);
        assertEquals("3 apples", parsed.get(0));
        assertEquals("line one\nline two\n\"quoted\" C:\\path", parsed.get(1));

        // A model that introduces or explains its answer is still read.
        assertEquals("你好", OpenAiChatTranslationProvider.parseJsonBatch(
                "Sure! Here it is:\n{\"1\": \"你好\"}\nLet me know if you need anything else.", 1)
                .get(0));

        // A missing key leaves a hole for that line only; an extra key is ignored rather than
        // failing a reply that answered every line.
        List<String> missing = OpenAiChatTranslationProvider.parseJsonBatch(
                "{\"1\": \"一\", \"3\": \"三\"}", 3);
        assertEquals("一", missing.get(0));
        assertEquals(null, missing.get(1));
        assertEquals("三", missing.get(2));
        List<String> extra = OpenAiChatTranslationProvider.parseJsonBatch(
                "{\"1\": \"一\", \"2\": \"二\", \"99\": \"多\"}", 2);
        assertEquals("一", extra.get(0));
        assertEquals("二", extra.get(1));

        // An empty value, a non-string value and a key that is not a line number are all holes.
        List<String> odd = OpenAiChatTranslationProvider.parseJsonBatch(
                "{\"1\": \"  \", \"2\": null, \"note\": \"hi\"}", 2);
        assertEquals(null, odd.get(0));
        assertEquals(null, odd.get(1));

        // Anything that is not an object carries no batch at all, so the numbered parser gets its
        // turn and, failing that, every line is translated on its own.
        assertEquals(null, OpenAiChatTranslationProvider.parseJsonBatch("[\"一\", \"二\"]", 2));
        assertEquals(null, OpenAiChatTranslationProvider.parseJsonBatch("一\n二", 2));
        assertEquals(null, OpenAiChatTranslationProvider.parseJsonBatch("{\"1\": \"一\"", 1));
        assertEquals(null, OpenAiChatTranslationProvider.parseJsonBatch("", 1));
        assertEquals(null, OpenAiChatTranslationProvider.parseJsonBatch(null, 1));

        // The numbered list the protocol used before JSON still parses, including a hole.
        List<String> numbered = OpenAiChatTranslationProvider.parseNumberedBatch(
                "1. 你好\n2. 歡迎回來", 2);
        assertEquals("你好", numbered.get(0));
        assertEquals("歡迎回來", numbered.get(1));
        List<String> numberedHole = OpenAiChatTranslationProvider.parseNumberedBatch(
                "1. 你好\n3. 再見", 3);
        assertEquals("你好", numberedHole.get(0));
        assertEquals(null, numberedHole.get(1));
        assertEquals("再見", numberedHole.get(2));
        // Prose, a duplicate number or an unnumbered line refuses the whole list rather than putting
        // a translation on the wrong line.
        assertEquals(null, OpenAiChatTranslationProvider.parseNumberedBatch("Here you go", 1));
        assertEquals(null, OpenAiChatTranslationProvider.parseNumberedBatch("1. 一\n1. 二", 2));
        assertEquals(null, OpenAiChatTranslationProvider.parseNumberedBatch("1. 一\n二", 2));
        assertEquals(null, OpenAiChatTranslationProvider.parseNumberedBatch("", 1));
    }

    /**
     * Every quality mode has to describe the JSON batch contract, and the custom-prompt guardrail has
     * to reinstate it, because the parser keys the reply by input line number.
     */
    private static void describesTheJsonBatchProtocolInEveryQualityMode() {
        TranslationRequest request = new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT);
        for (TranslationQuality quality : TranslationQuality.values()) {
            String prompt = TranslationPrompt.batch(
                    new TranslationPrompt.Settings(quality, ""), request);
            assertTrue(prompt.contains("Traditional Chinese (Taiwan, zh-TW)"));
            assertTrue(prompt.contains("JSON object"));
        }
        String fast = TranslationPrompt.batch(
                new TranslationPrompt.Settings(TranslationQuality.FAST, ""), request);
        String standard = TranslationPrompt.batch(
                new TranslationPrompt.Settings(TranslationQuality.STANDARD, ""), request);
        String high = TranslationPrompt.batch(
                new TranslationPrompt.Settings(TranslationQuality.HIGH, ""), request);
        assertTrue(fast.length() < standard.length());
        assertTrue(standard.length() < high.length());
        assertTrue(high.contains("Preserve the tone, register and terminology"));
        assertTrue(high.contains("Do not add, remove, reorder or summarize any meaning"));
        // The shape, the key rule and the escaping rule are stated in the two detailed modes.
        assertTrue(standard.contains("Reply with one JSON object, for example "
                + "{\"1\": \"translation of value 1\", \"2\": \"translation of value 2\"}"));
        assertTrue(standard.contains("Every key of the user object must appear exactly once"));
        assertTrue(standard.contains("Write a line break inside a translation as \\n"));
        assertTrue(standard.contains("Reply with only the JSON object"));
        assertTrue(!fast.contains("for example"));

        // A custom prompt replaces the instruction set but cannot switch the output contract off.
        String custom = TranslationPrompt.batch(
                new TranslationPrompt.Settings(
                        TranslationQuality.HIGH, "Translate the values to {target}."),
                request);
        assertTrue(custom.startsWith("Translate the values to "));
        assertTrue(!custom.contains("{target}"));
        assertTrue(custom.contains("Reply with one JSON object"));
        assertTrue(custom.contains("no extra keys and no missing keys"));
        assertTrue(!custom.contains("Preserve the tone, register and terminology"));
        assertTrue(!custom.contains("You are a professional Minecraft"));
    }

    /**
     * A text containing line breaks now batches: the request is a JSON object, so the newline travels
     * as an escape instead of ending the entry, and the reply's escaped newline comes back as a real
     * line break.
     */
    private static void batchesMultiLineTextsWithJsonEscapes() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Integer> requests = new AtomicReference<Integer>(Integer.valueOf(0));
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                body.set(readRequest(socket.getInputStream(),
                        "POST /v1/chat/completions HTTP/1.").body);
                requests.set(Integer.valueOf(requests.get().intValue() + 1));
                String content = "{\"1\": \"甲\\n乙\", \"2\": \"丙\\n丁\"}";
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":"
                                + JsonStrings.quote(content) + "}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-multiline-batch");
        serverThread.setDaemon(true);
        serverThread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-model", "openai-compatible");
            provider.setBatchWindowMillis(600L);
            AtomicReference<String> first = new AtomicReference<String>();
            AtomicReference<String> second = new AtomicReference<String>();
            AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
            Thread one = new Thread(() -> {
                try {
                    first.set(provider.translate(new TranslationRequest(
                            "a\nb", "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-multiline-one");
            Thread two = new Thread(() -> {
                try {
                    second.set(provider.translate(new TranslationRequest(
                            "c\nd", "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-multiline-two");
            one.setDaemon(true);
            two.setDaemon(true);
            one.start();
            two.start();
            one.join(5000);
            two.join(5000);
            if (failure.get() != null) {
                throw new AssertionError("Batched multi-line translation failed", failure.get());
            }
            assertEquals(1, requests.get().intValue());
            // Which text landed on which key follows the order the threads reached the batch, so the
            // two answers are checked as a set.
            List<String> translated = Arrays.asList(first.get(), second.get());
            assertTrue(translated.contains("甲\n乙"));
            assertTrue(translated.contains("丙\n丁"));
            // Both texts travel inside one JSON object, with their line breaks escaped: the decoded
            // user message carries the two characters \n, never a real line break.
            String user = JsonStrings.readStringPath(body.get(), "messages[1].content");
            assertTrue(user.startsWith("{") && user.endsWith("}"));
            assertTrue(user.contains("\"a\\nb\""));
            assertTrue(user.contains("\"c\\nd\""));
            assertTrue(user.contains("\"1\":") && user.contains("\"2\":"));
            assertFalse(user.contains("\n"));
        } finally {
            server.close();
            serverThread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local multi-line batch server failed", serverFailure.get());
        }
    }

    /**
     * A reply that answers some of the batch must cost one request per unanswered line, not a resend
     * of the whole batch.
     *
     * <p>The local server answers only the entry that asks to be kept, whichever line that turns out
     * to be, so the assertion does not depend on the order the two threads reached the batch.
     */
    private static void retriesOnlyTheLinesTheBatchMissed() throws Exception {
        ServerSocket server = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(8000);
        AtomicReference<Integer> requests = new AtomicReference<Integer>(Integer.valueOf(0));
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try {
                for (int index = 0; index < 3; index++) {
                    servePartialBatchRequest(server, requests);
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-partial-batch");
        serverThread.setDaemon(true);
        serverThread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-model", "openai-compatible");
            provider.setBatchWindowMillis(600L);
            List<String> results = Collections.synchronizedList(new ArrayList<String>());
            AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
            List<Thread> threads = new ArrayList<Thread>();
            for (String text : Arrays.asList("keep me", "alpha", "beta")) {
                Thread worker = new Thread(() -> {
                    try {
                        results.add(provider.translate(new TranslationRequest(
                                text, "auto", "zh-TW", TextKind.CHAT)));
                    } catch (Throwable problem) {
                        failure.compareAndSet(null, problem);
                    }
                }, "provider-self-test-partial-" + text);
                worker.setDaemon(true);
                threads.add(worker);
            }
            for (Thread worker : threads) {
                worker.start();
            }
            for (Thread worker : threads) {
                worker.join(5000);
            }
            if (failure.get() != null) {
                throw new AssertionError("Partially answered batch failed", failure.get());
            }
            // One batch plus one request for each of the two lines it did not answer.
            assertEquals(3, requests.get().intValue());
            assertEquals(3, results.size());
            assertTrue(results.contains("KEPT"));
            assertTrue(results.contains("SINGLE:alpha"));
            assertTrue(results.contains("SINGLE:beta"));
        } finally {
            server.close();
            serverThread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local partial-batch server failed", serverFailure.get());
        }
    }

    /**
     * Serves one request of the partial-batch scenario.
     *
     * <p>A JSON batch is answered with only the line whose value is {@code "keep me"}; anything
     * else gets a single-line reply, which is how the provider learns the other two lines were
     * missed and has to ask for them again.
     */
    private static void servePartialBatchRequest(ServerSocket server, AtomicReference<Integer> requests)
            throws IOException {
        try (Socket socket = server.accept()) {
            String body = readRequest(socket.getInputStream(),
                    "POST /v1/chat/completions HTTP/1.").body;
            requests.set(Integer.valueOf(requests.get().intValue() + 1));
            String user = JsonStrings.readStringPath(body, "messages[1].content");
            String content;
            if (user != null && user.trim().startsWith("{")) {
                String key = "";
                Object parsedRequest = JsonStrings.parse(user);
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) parsedRequest).entrySet()) {
                    if ("keep me".equals(entry.getValue())) {
                        key = String.valueOf(entry.getKey());
                    }
                }
                content = "{\"" + key + "\": \"KEPT\"}";
            } else {
                content = "SINGLE:" + user;
            }
            writeResponse(socket.getOutputStream(), 200,
                    "{\"choices\":[{\"message\":{\"content\":"
                            + JsonStrings.quote(content) + "}}]}");
        }
    }

    /**
     * The batch asks for a JSON object with the field this endpoint understands, and an endpoint that
     * answers 400 to that field is retried once without it and never asked again.
     */
    private static void asksForAJsonObjectAndStopsAskingWhenRefused() throws Exception {
        ServerSocket server = new ServerSocket(0, 4, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(8000);
        List<String> bodies = Collections.synchronizedList(new ArrayList<String>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try {
                for (int index = 0; index < 3; index++) {
                    serveJsonObjectRequest(server, bodies, index);
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-json-output");
        serverThread.setDaemon(true);
        serverThread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-model", "openai-compatible");
            provider.setBatchWindowMillis(600L);
            List<String> first = translateTogether(provider, "Hello", "Welcome back");
            List<String> second = translateTogether(provider, "Bye", "See you");
            assertEquals(3, bodies.size());
            assertEquals(2, first.size());
            assertTrue(first.contains("你好"));
            assertTrue(first.contains("歡迎回來"));
            assertEquals(2, second.size());
            assertTrue(second.contains("再見"));
            assertTrue(second.contains("下次見"));
            // The first attempt asked for the object; the retry and every later batch do not.
            assertTrue(bodies.get(0).contains("\"response_format\":{\"type\":\"json_object\"}"));
            assertFalse(bodies.get(1).contains("response_format"));
            assertFalse(bodies.get(2).contains("response_format"));
        } finally {
            server.close();
            serverThread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local JSON-output server failed", serverFailure.get());
        }
    }

    /**
     * Serves one request of the JSON-output scenario.
     *
     * <p>The first attempt is refused with the error a relay gives when it does not understand
     * {@code response_format}; the retry and every later batch are answered with a numbered JSON
     * object so the batch protocol has something to parse.
     */
    private static void serveJsonObjectRequest(ServerSocket server, List<String> bodies, int index)
            throws IOException {
        try (Socket socket = server.accept()) {
            String body = readRequest(socket.getInputStream(),
                    "POST /v1/chat/completions HTTP/1.").body;
            bodies.add(body);
            if (index == 0) {
                writeResponse(socket.getOutputStream(), 400,
                        "{\"error\":\"Unrecognized request argument supplied: "
                                + "response_format\"}");
                return;
            }
            String content = index == 1
                    ? "{\"1\": \"你好\", \"2\": \"歡迎回來\"}"
                    : "{\"1\": \"再見\", \"2\": \"下次見\"}";
            writeResponse(socket.getOutputStream(), 200,
                    "{\"choices\":[{\"message\":{\"content\":"
                            + JsonStrings.quote(content) + "}}]}");
        }
    }

    /** Translates two texts concurrently so they land in one batch, and collects both results. */
    private static List<String> translateTogether(
            TranslationProvider provider, String left, String right) throws Exception {
        List<String> results = Collections.synchronizedList(new ArrayList<String>());
        AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
        List<Thread> threads = new ArrayList<Thread>();
        for (String text : Arrays.asList(left, right)) {
            Thread worker = new Thread(() -> {
                try {
                    results.add(provider.translate(new TranslationRequest(
                            text, "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-together-" + text);
            worker.setDaemon(true);
            threads.add(worker);
        }
        for (Thread worker : threads) {
            worker.start();
        }
        for (Thread worker : threads) {
            worker.join(5000);
        }
        if (failure.get() != null) {
            throw new AssertionError("Batched translation failed", failure.get());
        }
        return results;
    }

    /**
     * The output-format capability is declared per provider, in that provider's own dialect, instead
     * of being hardcoded in a shared request builder.
     */
    private static void declaresTheJsonOutputModeOfEachProvider() {
        assertEquals(JsonOutputMode.RESPONSE_MIME_TYPE, GeminiTranslationProvider.jsonOutputMode());
        assertEquals(JsonOutputMode.PREFILL, ClaudeTranslationProvider.jsonOutputMode());
        assertEquals(JsonOutputMode.NONE, DeepLTranslationProvider.jsonOutputMode());

        GeminiTranslationProvider gemini = new GeminiTranslationProvider(
                GeminiTranslationProvider.DEFAULT_ENDPOINT, "key", "gemini-2.5-flash");
        String plainGemini = gemini.requestBody("Hello", "system", 100, false);
        assertFalse(plainGemini.contains("responseMimeType"));
        String jsonGemini = gemini.requestBody("Hello", "system", 100, true);
        assertTrue(jsonGemini.contains("\"responseMimeType\":\"application/json\""));
        assertTrue(jsonGemini.contains("\"maxOutputTokens\":100"));
        assertFalse(plainGemini.contains("thinkingConfig"));
        String gemma = new GeminiTranslationProvider(GeminiTranslationProvider.DEFAULT_ENDPOINT, "key",
                "models/gemma-4-26b-a4b-it").requestBody("Hello", "system", 100, true);
        assertTrue(gemma.endsWith("\"maxOutputTokens\":100,\"responseMimeType\":\"application/json\","
                + "\"thinkingConfig\":{\"thinkingLevel\":\"minimal\"}}}"));
        // The reasoning travels in the same array as the answer and must never be shown as one.
        assertEquals("\u4F60\u597D", GeminiTranslationProvider.extractContent(
                "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"The user wants\",\"thought\":true},"
                        + "{\"text\":\"\u4F60\",\"thought\":false},{\"text\":\"\u597D\"}]}}]}"));
        assertEquals(null, GeminiTranslationProvider.extractContent(
                "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hm\",\"thought\":true}]}}]}"));

        ClaudeTranslationProvider claude = new ClaudeTranslationProvider(
                ClaudeTranslationProvider.DEFAULT_ENDPOINT, "key", "claude-sonnet-4-5");
        String plainClaude = claude.requestBody("Hello", "system", 100, false, false);
        assertFalse(plainClaude.contains("assistant"));
        String jsonClaude = claude.requestBody("Hello", "system", 100, false, true);
        assertTrue(jsonClaude.contains("\"role\":\"assistant\""));
        assertTrue(jsonClaude.contains("\"content\":\"{\""));
    }

    private static void parsesNestedProviderResponses() {
        String json = "{\"choices\":[{\"message\":{\"content\":\"Hello \\\"Steve\\\"\"}}],"
                + "\"translation\":[\"你好\"],\"data\":{\"dst\":\"完成\"}}";
        assertEquals("Hello \"Steve\"", JsonStrings.readStringPath(
                json, "choices[0].message.content"));
        assertEquals("你好", JsonStrings.readStringPath(json, "$.translation[0]"));
        assertEquals("完成", JsonStrings.readStringPath(json, "data.dst"));
        assertEquals(null, JsonStrings.readStringPath(json, "choices[1].message.content"));
    }

    private static void parsesBaiduMultiLineTransResult() {
        String json = "{\"from\":\"en\",\"to\":\"zh\",\"trans_result\":["
                + "{\"src\":\"Hello\",\"dst\":\"你好\"},"
                + "{\"src\":\"World\",\"dst\":\"世界\"}]}";
        assertEquals("你好\n世界", BaiduTranslationProvider.parseTranslatedText(json));
    }

    private static void parsesOpenAiResponseWithReasoningContent() {
        String json = "{\"choices\":[{\"message\":{"
                + "\"role\":\"assistant\","
                + "\"reasoning_content\":\"thinking about content\","
                + "\"content\":\"你好世界\"}}]}";
        assertEquals("你好世界", OpenAiChatTranslationProvider.extractContent(json));
    }

    private static void computesKnownHashes() {
        assertEquals("5d41402abc4b2a76b9719d911017c592", CryptoSupport.md5Hex("hello"));
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
                CryptoSupport.sha256Hex("hello"));
        assertEquals("XUFAKrxLKna5cZ2REBfFkg==", CryptoSupport.md5Base64("hello"));
        assertEquals("LPJNul+wow4m6DsqxbninhsWHlwfp0JecwQzYpOLmCQ=", CryptoSupport.sha256Base64("hello"));
        assertEquals("Thu, 01 Jan 1970 00:00:00 GMT", CryptoSupport.rfc1123(new java.util.Date(0L)));
    }

    private static void truncatesYoudaoSignaturesByCodePoint() {
        assertEquals("short", YoudaoTranslationProvider.signatureInput("short"));
        String longText = "0123456789ABCDEFGHIJKLMNO";
        assertEquals("012345678925FGHIJKLMNO", YoudaoTranslationProvider.signatureInput(longText));
        String emoji = "😀😀😀😀😀😀😀😀😀😀abcdefghijK";
        assertEquals("😀😀😀😀😀😀😀😀😀😀21bcdefghijK", YoudaoTranslationProvider.signatureInput(emoji));
    }

    private static void expandsCustomTemplatesSafely() {
        String expanded = CustomHttpJsonTranslationProvider.expand(
                "{\"q\":${textJson},\"from\":${sourceJson},\"to\":${targetJson},\"key\":${apiKeyJson}}",
                "Hello \"Alex\"", "auto", "zh", "secret");
        assertEquals("{\"q\":\"Hello \\\"Alex\\\"\",\"from\":\"auto\",\"to\":\"zh\",\"key\":\"secret\"}",
                expanded);
        assertEquals("{\"q\":\"Keep ${apiKey} literal\",\"key\":\"secret\"}",
                CustomHttpJsonTranslationProvider.expand(
                        "{\"q\":${textJson},\"key\":${apiKeyJson}}",
                        "Keep ${apiKey} literal", "auto", "zh", "secret"));
    }

    private static void rejectsUnsafeCustomHeaders() {
        assertThrows(() -> new CustomHttpJsonTranslationProvider(
                "https://example.com/translate", "POST", "application/json",
                "{\"q\":${textJson}}", "translatedText",
                Collections.singletonMap("Host", "attacker.example"), "", new HttpJsonClient(1000, 1000)));
        assertThrows(() -> new CustomHttpJsonTranslationProvider(
                "https://example.com/translate", "POST", "application/json",
                "{\"q\":${textJson}}", "translatedText",
                Collections.singletonMap("X-Test", "ok\r\nInjected: yes"), "", new HttpJsonClient(1000, 1000)));
    }

    private static void rejectsUnsignedProviderPaths() {
        assertThrows(() -> new VolcengineMachineTranslationProvider(
                "https://translate.volcengineapi.com/not-root", "id", "secret", "cn-north-1",
                new HttpJsonClient(1000, 1000)));
        assertThrows(() -> new TencentTmtProvider(
                "https://tmt.tencentcloudapi.com/not-root", "id", "secret",
                new HttpJsonClient(1000, 1000)));
        assertThrows(() -> new AliyunMachineTranslationProvider(
                "https://mt.cn-hangzhou.aliyuncs.com/api/translate/web/general?unsigned=yes",
                "id", "secret", new HttpJsonClient(1000, 1000)));
        assertThrows(() -> new IflytekNiuTransProvider(
                "https://ntrans.xfyun.cn/v2/ots?unsigned=yes", "app", "key", "secret",
                new HttpJsonClient(1000, 1000)));
        assertThrows(() -> new HuaweiCloudTranslationProvider(
                "https://nlp-ext.cn-north-4.myhuaweicloud.com/unexpected", "project", "token",
                new HttpJsonClient(1000, 1000)));
    }

    private static void sendsCustomRequestsAndRetriesTransientFailures() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicInteger attempts = new AtomicInteger();
        AtomicReference<String> requestBody = new AtomicReference<String>();
        AtomicReference<String> authorization = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 2; index++) {
                    try (Socket socket = server.accept()) {
                        HttpRequest request = readRequest(socket.getInputStream());
                        attempts.incrementAndGet();
                        requestBody.set(request.body);
                        authorization.set(request.headers.get("authorization"));
                        String response = index == 0
                                ? "{\"error\":\"try later\"}"
                                : "{\"data\":{\"translation\":\"你好\"}}";
                        writeResponse(socket.getOutputStream(), index == 0 ? 429 : 200, response);
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-http");
        thread.setDaemon(true);
        thread.start();
        try {
            Map<String, String> headers = new LinkedHashMap<String, String>();
            headers.put("Authorization", "Token ${apiKey}");
            TranslationProvider custom = new CustomHttpJsonTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/translate", "PUT",
                    "application/json", "{\"q\":${textJson},\"to\":${targetJson}}",
                    "data.translation", headers, "local-secret", new HttpJsonClient(2000, 2000));
            TranslationProvider resilient = new ResilientTranslationProvider(custom, 2, 0);
            String result = resilient.translate(new TranslationRequest(
                    "Hello \"Steve\"", "auto", "zh-CN", TextKind.CHAT));
            assertEquals("你好", result);
            assertEquals(2, attempts.get());
            assertEquals("Token local-secret", authorization.get());
            assertTrue(requestBody.get().contains("Hello \\\"Steve\\\""));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local custom API test server failed", serverFailure.get());
        }
    }

    private static void reportsRefusedLocalServicesWithoutRetrying() throws Exception {
        URI endpoint = URI.create("http://127.0.0.1:8080/v1/chat/completions?token=secret");
        TranslationEndpointUnavailableException refused =
                TranslationEndpointUnavailableException.connectionRefused(
                        endpoint, new ConnectException("Connection refused: getsockopt"));
        assertTrue(refused.getMessage().contains("本机翻译服务未启动（127.0.0.1:8080）"));
        assertFalse(refused.getMessage().contains("chat/completions"));
        assertFalse(refused.getMessage().contains("secret"));
        assertFalse(refused.getMessage().contains("getsockopt"));

        ServerSocket unusedPort = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        int port = unusedPort.getLocalPort();
        unusedPort.close();
        try {
            new HttpJsonClient(1000, 1000).post(
                    URI.create("http://127.0.0.1:" + port + "/translate?token=not-for-logs"),
                    "{}", "");
            throw new AssertionError("Expected a refused local translation connection");
        } catch (TranslationEndpointUnavailableException expected) {
            assertTrue(expected.getMessage().contains("本机翻译服务未启动（127.0.0.1:" + port + "）"));
            assertFalse(expected.getMessage().contains("not-for-logs"));
        }

        AtomicInteger attempts = new AtomicInteger();
        TranslationProvider unavailable = new TranslationProvider() {
            @Override
            public String id() {
                return "unavailable-local-test";
            }

            @Override
            public String translate(TranslationRequest request) throws Exception {
                attempts.incrementAndGet();
                throw refused;
            }
        };
        TranslationProvider resilient = new ResilientTranslationProvider(unavailable, 5, 0);
        assertThrows(() -> resilient.translate(new TranslationRequest(
                "Server restarting", "auto", "zh-CN", TextKind.CHAT)));
        assertEquals(1, attempts.get());
    }

    /**
     * A streaming answer must be reported piece by piece, and the assembled result must be exactly
     * the concatenation of those pieces. The server writes seven bytes at a time, so a read boundary
     * lands inside a line and inside a multi-byte character — which is what a real network does to
     * the stream, and what the reader has to survive.
     *
     * <p>The answer is long enough to cross {@link ProviderSupport#PARTIAL_TEXT_STEP_CHARS} more than
     * once. A five-character answer made the assertion this replaces ({@code partials.size() <= 3})
     * true whether the answer was published in three steps, in one closing step, or not at all; the
     * short case has its own contract in {@code publishesPreviewsAtTheDocumentedSteps}.
     */
    private static void streamsOpenAiResponsesAsTheyArrive() throws Exception {
        // Eight deltas of twelve characters: 36, 72 and 96 characters cross the step, so the
        // throttle, its repeat and the closing publish are each observable.
        StringBuilder twelve = new StringBuilder();
        for (int index = 0; index < 12; index++) {
            twelve.append('\u5b57');
        }
        String delta = twelve.toString();
        StringBuilder answer = new StringBuilder(96);
        StringBuilder stream = new StringBuilder();
        for (int index = 0; index < 8; index++) {
            answer.append(delta);
            stream.append("data: {\"choices\":[{\"delta\":{\"content\":\"").append(delta)
                    .append("\"}}]}\n\n");
        }
        stream.append("data: [DONE]\n\n");
        String expected = answer.toString();
        String streamBody = stream.toString();

        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                HttpRequest request = readRequest(socket.getInputStream(),
                        "POST /v1/chat/completions HTTP/1.");
                body.set(request.body);
                writeEventStream(socket.getOutputStream(), streamBody);
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-stream");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "stream-model", "openai-compatible");
            PartialCollector collector = new PartialCollector();
            // A source this long is what makes a 96-character answer legitimate: the validator bounds
            // the answer relative to the source and nothing else.
            String translated = provider.translateStreaming(new TranslationRequest(
                    "Hello there, this is a longer line to translate", "auto", "zh-TW",
                    TextKind.CHAT), collector);
            assertEquals(expected, translated);
            // The answer really was published while it arrived: more than one preview, each longer
            // than the last, and the last one is the complete translation.
            List<String> partials = collector.snapshot();
            assertTrue(partials.size() >= 2);
            assertTrue(partials.get(0).length() >= ProviderSupport.PARTIAL_TEXT_STEP_CHARS);
            for (int index = 1; index < partials.size(); index++) {
                assertTrue(partials.get(index).length() > partials.get(index - 1).length());
            }
            assertEquals(expected, partials.get(partials.size() - 1));
            assertTrue(body.get().contains("\"stream\":true"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local streaming test server failed", serverFailure.get());
        }
    }

    /**
     * The throttle contract itself: one preview per step, and exactly one closing preview.
     *
     * <p>An answer shorter than a step gets no intermediate preview at all — that trade-off is what
     * keeps a six-character HUD line from repainting twenty times — and a longer one is published at
     * every step and once more at the end, so the preview never stops short of the answer.
     */
    private static void publishesPreviewsAtTheDocumentedSteps() {
        PartialCollector shortAnswer = new PartialCollector();
        ProviderSupport.PreviewPublisher shortPublisher =
                new ProviderSupport.PreviewPublisher(shortAnswer);
        shortPublisher.append("\u4f60");
        shortPublisher.append("\u4f60\u597d\uff0c\u4e16");
        shortPublisher.finish("\u4f60\u597d\uff0c\u4e16\u754c");
        assertEquals(Collections.singletonList("\u4f60\u597d\uff0c\u4e16\u754c"),
                shortAnswer.snapshot());

        StringBuilder twelve = new StringBuilder();
        for (int index = 0; index < 12; index++) {
            twelve.append('\u5b57');
        }
        PartialCollector longAnswer = new PartialCollector();
        ProviderSupport.PreviewPublisher longPublisher =
                new ProviderSupport.PreviewPublisher(longAnswer);
        StringBuilder accumulated = new StringBuilder(96);
        for (int index = 0; index < 8; index++) {
            accumulated.append(twelve);
            longPublisher.append(accumulated);
        }
        longPublisher.finish(accumulated);
        List<String> partials = longAnswer.snapshot();
        assertEquals(3, partials.size());
        assertEquals(ProviderSupport.PARTIAL_TEXT_STEP_CHARS * 3, partials.get(2).length());
        assertEquals(accumulated.toString(), partials.get(2));
    }

    /** One twelve-character fragment of a Chinese answer. */
    private static String streamedFragment() {
        StringBuilder fragment = new StringBuilder(12);
        for (int index = 0; index < 12; index++) {
            fragment.append('\u5b57');
        }
        return fragment.toString();
    }

    /**
     * Eight twelve-character fragments: 96 characters, which crosses the preview step at 36, 72 and
     * 96, so one stream exercises both the throttle and the closing publish.
     */
    private static List<String> streamedFragments() {
        return Collections.nCopies(8, streamedFragment());
    }

    /** The whole answer {@link #streamedFragments()} spells out. */
    private static String streamedAnswer(List<String> fragments) {
        StringBuilder answer = new StringBuilder(96);
        for (int index = 0; index < fragments.size(); index++) {
            answer.append(fragments.get(index));
        }
        return answer.toString();
    }

    /**
     * Claude's success path publishes the answer while it arrives.
     *
     * <p>Only the OpenAI-compatible provider had a streaming test, and its assertion was satisfied by
     * a single closing callback; this path and Gemini's were never executed by any test at all. A
     * copy whose closing test drifted — the preview stopping at the last step, or the complete answer
     * being discarded and the line paid for twice — left the build green.
     */
    private static void streamsClaudeResponsesAsTheyArrive() throws Exception {
        List<String> fragments = streamedFragments();
        String expected = streamedAnswer(fragments);
        StringBuilder stream = new StringBuilder();
        for (int index = 0; index < fragments.size(); index++) {
            stream.append("data: {\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",")
                    .append("\"text\":\"").append(fragments.get(index)).append("\"}}\n\n");
        }
        stream.append("data: {\"type\":\"message_stop\"}\n\n");
        String streamBody = stream.toString();

        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                HttpRequest request = readRequest(
                        socket.getInputStream(), "POST /v1/messages HTTP/1.");
                body.set(request.body);
                writeEventStream(socket.getOutputStream(), streamBody);
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-claude-stream");
        thread.setDaemon(true);
        thread.start();
        try {
            ClaudeTranslationProvider provider = new ClaudeTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/messages",
                    "claude-secret", "claude-test", new HttpJsonClient(2000, 2000),
                    TranslationPrompt.Settings.standard());
            PartialCollector collector = new PartialCollector();
            String translated = provider.translateStreaming(new TranslationRequest(
                    "Hello there, this is a longer line to translate", "auto", "zh-TW",
                    TextKind.CHAT), collector);
            assertEquals(expected, translated);
            List<String> partials = collector.snapshot();
            assertTrue(partials.size() >= 2);
            for (int index = 1; index < partials.size(); index++) {
                assertTrue(partials.get(index).length() > partials.get(index - 1).length());
            }
            assertEquals(expected, partials.get(partials.size() - 1));
            assertTrue(body.get().contains("\"stream\":true"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local Claude streaming test server failed", serverFailure.get());
        }
    }

    /**
     * Gemini's success path publishes the answer while it arrives, and the finish reason on the last
     * chunk is what proves the stream ended.
     */
    private static void streamsGeminiResponsesAsTheyArrive() throws Exception {
        List<String> fragments = streamedFragments();
        String expected = streamedAnswer(fragments);
        // The first event is reasoning only: it must reach neither the preview nor the answer.
        StringBuilder stream = new StringBuilder("data: {\"candidates\":[{\"content\":{\"parts\":["
                + "{\"text\":\"The user wants a translation\",\"thought\":true}]}}]}\n\n");
        for (int index = 0; index < fragments.size(); index++) {
            String finish = index == fragments.size() - 1 ? ",\"finishReason\":\"STOP\"" : "";
            stream.append("data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"")
                    .append(fragments.get(index)).append("\"}]}").append(finish).append("}]}\n\n");
        }
        String streamBody = stream.toString();

        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> requestLine = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                HttpRequest request = readRequest(
                        socket.getInputStream(), "POST /v1beta/models/");
                requestLine.set(request.requestLine);
                writeEventStream(socket.getOutputStream(), streamBody);
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-gemini-stream");
        thread.setDaemon(true);
        thread.start();
        try {
            GeminiTranslationProvider provider = new GeminiTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1beta/models",
                    "gemini-secret", "gemini-test", new HttpJsonClient(2000, 2000),
                    TranslationPrompt.Settings.standard());
            PartialCollector collector = new PartialCollector();
            String translated = provider.translateStreaming(new TranslationRequest(
                    "Hello there, this is a longer line to translate", "auto", "zh-TW",
                    TextKind.CHAT), collector);
            assertEquals(expected, translated);
            List<String> partials = collector.snapshot();
            assertTrue(partials.size() >= 2);
            for (int index = 1; index < partials.size(); index++) {
                assertTrue(partials.get(index).length() > partials.get(index - 1).length());
            }
            assertEquals(expected, partials.get(partials.size() - 1));
            assertTrue(requestLine.get().contains("streamGenerateContent?alt=sse"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local Gemini streaming test server failed", serverFailure.get());
        }
    }

    /**
     * An endpoint that answers with an ordinary JSON document instead of an event stream must still
     * translate: the plain path takes over and produces exactly what a non-streaming caller has
     * always received. The endpoint is then remembered, so the next line does not pay for the same
     * discovery again.
     */
    private static void fallsBackWhenTheEndpointCannotStream() throws Exception {
        ServerSocket server = new ServerSocket(0, 3, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        final List<String> bodies = Collections.synchronizedList(new ArrayList<String>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 3; index++) {
                    try (Socket socket = server.accept()) {
                        HttpRequest request = readRequest(socket.getInputStream(),
                                "POST /v1/chat/completions HTTP/1.");
                        bodies.add(request.body);
                        writeResponse(socket.getOutputStream(), 200,
                                "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-no-stream");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "plain-model", "openai-compatible");
            PartialCollector collector = new PartialCollector();
            // (c) the streaming attempt is abandoned and the fallback result is correct.
            assertEquals("你好", provider.translateStreaming(new TranslationRequest(
                    "Hello", "auto", "zh-TW", TextKind.CHAT), collector));
            assertEquals(Collections.singletonList("你好"), collector.snapshot());
            assertEquals("你好", provider.translate(new TranslationRequest(
                    "Hello", "auto", "zh-TW", TextKind.CHAT)));
            assertEquals(3, bodies.size());
            assertTrue(bodies.get(0).contains("\"stream\":true"));
            assertTrue(bodies.get(1).contains("\"stream\":false"));
            // The endpoint is known not to stream now, so the third request never asks again.
            assertTrue(bodies.get(2).contains("\"stream\":false"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local non-streaming test server failed", serverFailure.get());
        }
    }

    /**
     * A thinking model that streams only its chain of thought has produced no translation. That is
     * exactly the case the non-streaming path repairs by raising the completion budget, and streaming
     * must not bypass the repair: the follow-up request carries the larger budget, and the reasoning
     * text is never shown or returned as the answer.
     */
    private static void upgradesTheBudgetWhenAStreamCarriesOnlyReasoning() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> streamedBody = new AtomicReference<String>();
        AtomicReference<String> retryBody = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                try (Socket socket = server.accept()) {
                    streamedBody.set(readRequest(socket.getInputStream(),
                            "POST /v1/chat/completions HTTP/1.").body);
                    writeEventStream(socket.getOutputStream(),
                            "data: {\"choices\":[{\"delta\":{\"reasoning_content\":\"thinking\"}}]}\n\n"
                            + "data: [DONE]\n\n");
                }
                try (Socket socket = server.accept()) {
                    retryBody.set(readRequest(socket.getInputStream(),
                            "POST /v1/chat/completions HTTP/1.").body);
                    writeResponse(socket.getOutputStream(), 200,
                            "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-reasoning-stream");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "thinking-model", "openai-compatible");
            PartialCollector collector = new PartialCollector();
            assertEquals("你好", provider.translateStreaming(new TranslationRequest(
                    "Hello", "auto", "zh-TW", TextKind.CHAT), collector));
            assertEquals(Collections.singletonList("你好"), collector.snapshot());
            assertTrue(streamedBody.get().contains("\"stream\":true"));
            assertTrue(streamedBody.get().contains("\"max_tokens\":512"));
            // (d) the budget was raised for the retry, exactly as the non-streaming path raises it.
            assertTrue(retryBody.get().contains("\"stream\":false"));
            assertTrue(retryBody.get().contains("\"max_tokens\":16384"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local reasoning stream test server failed", serverFailure.get());
        }
    }

    /**
     * A caller with nothing to publish must not pay for a streaming attempt, and must not be handed a
     * null listener to dereference either: it gets the plain path and its single request.
     */
    private static void skipsStreamingWhenThereIsNoListener() throws Exception {
        ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                body.set(readRequest(socket.getInputStream(),
                        "POST /v1/chat/completions HTTP/1.").body);
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-null-listener");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "plain-model", "openai-compatible");
            assertEquals("你好", provider.translateStreaming(new TranslationRequest(
                    "Hello", "auto", "zh-TW", TextKind.CHAT), null));
            assertTrue(body.get().contains("\"stream\":false"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local null-listener test server failed", serverFailure.get());
        }
    }

    /**
     * Everything a real stream does to framing: comment lines, fields that are not payloads, CRLF,
     * a payload without the optional space after the colon, a payload split across reads, a
     * multi-byte character whose bytes straddle two reads, and a stream that ends without a trailing
     * newline.
     */
    private static void readsServerSentEventFramingEdgeCases() throws Exception {
        String stream = ": keep-alive\n"
                + "event: message\n"
                + "id: 7\n"
                + "data: {\"choices\":[{\"delta\":{\"content\":\"你\"}}]}\r\n"
                + "\r\n"
                + "data:{\"choices\":[{\"delta\":{\"content\":\"好\"}}]}\n"
                + "\n"
                + "data: [DONE]\n"
                + "\n";
        final List<String> payloads = new ArrayList<String>();
        int characters = ServerSentEvents.read(
                new SingleByteInputStream(stream.getBytes(StandardCharsets.UTF_8)),
                new ServerSentEvents.PayloadHandler() {
                    @Override
                    public boolean onData(String payload) {
                        payloads.add(payload);
                        return !"[DONE]".equals(payload);
                    }
                });
        assertEquals(3, payloads.size());
        assertEquals("{\"choices\":[{\"delta\":{\"content\":\"你\"}}]}", payloads.get(0));
        assertEquals("{\"choices\":[{\"delta\":{\"content\":\"好\"}}]}", payloads.get(1));
        // The sentinel is delivered like any other payload; the handler is what stops the read.
        assertEquals("[DONE]", payloads.get(2));
        assertTrue(characters > 0);

        final List<String> trailing = new ArrayList<String>();
        ServerSentEvents.read(
                new ByteArrayInputStream("data: last".getBytes(StandardCharsets.UTF_8)),
                new ServerSentEvents.PayloadHandler() {
                    @Override
                    public boolean onData(String payload) {
                        trailing.add(payload);
                        return true;
                    }
                });
        assertEquals(Collections.singletonList("last"), trailing);

        // Nearly out of time when the answer starts; the pause after it is still an ordinary one.
        final List<String> late = new ArrayList<String>();
        ServerSentEvents.read(
                new java.io.SequenceInputStream(
                        new ByteArrayInputStream("data: one\n".getBytes(StandardCharsets.UTF_8)),
                        new ByteArrayInputStream("data: two\n".getBytes(StandardCharsets.UTF_8)) {
                            @Override
                            public synchronized int read(byte[] target, int offset, int length) {
                                pause(400L);
                                return super.read(target, offset, length);
                            }
                        }),
                new ServerSentEvents.PayloadHandler() {
                    @Override
                    public boolean onData(String payload) {
                        late.add(payload);
                        return true;
                    }
                },
                System.nanoTime() + java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(200L));
        assertEquals(Arrays.asList("one", "two"), late);
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /** Collects the partial texts one streaming translation publishes. */
    private static final class PartialCollector implements TranslationStreamListener {
        private final List<String> partials = Collections.synchronizedList(new ArrayList<String>());

        @Override
        public void onPartialText(String partialText) {
            partials.add(partialText);
        }

        private List<String> snapshot() {
            synchronized (partials) {
                return new ArrayList<String>(partials);
            }
        }
    }

    /** Serves at most one byte per read, so every framing boundary is exercised. */
    private static final class SingleByteInputStream extends InputStream {
        private final byte[] content;
        private int offset;

        private SingleByteInputStream(byte[] content) {
            this.content = content;
        }

        @Override
        public int read() {
            return offset < content.length ? content[offset++] & 0xFF : -1;
        }

        @Override
        public int read(byte[] target, int start, int length) {
            if (offset >= content.length) {
                return -1;
            }
            target[start] = content[offset++];
            return 1;
        }
    }

    /** Writes an event-stream response in seven-byte slices, so reads never align with events. */
    private static void writeEventStream(OutputStream output, String body) throws IOException {
        output.write(("HTTP/1.1 200 OK\r\n"
                + "Content-Type: text/event-stream; charset=utf-8\r\n"
                + "Cache-Control: no-cache\r\n"
                + "Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        int slice = 7;
        for (int offset = 0; offset < bytes.length; offset += slice) {
            output.write(bytes, offset, Math.min(slice, bytes.length - offset));
            output.flush();
            try {
                Thread.sleep(1L);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        output.flush();
    }

    /**
     * The three throughput settings are clamped, never rejected: the configuration file is edited
     * by hand as often as by a settings screen, and a typo there must not stop translation.
     */
    private static void clampsTheThroughputSettings() {
        // Out of range, negative, non-numeric, empty and null all resolve to a usable number.
        assertEquals(16, TranslationTuning.clamp("999", 4, 1, 16));
        assertEquals(1, TranslationTuning.clamp("0", 4, 1, 16));
        assertEquals(1, TranslationTuning.clamp("-7", 4, 1, 16));
        assertEquals(4, TranslationTuning.clamp("many", 4, 1, 16));
        assertEquals(4, TranslationTuning.clamp("4.5", 4, 1, 16));
        assertEquals(4, TranslationTuning.clamp("", 4, 1, 16));
        assertEquals(4, TranslationTuning.clamp("   ", 4, 1, 16));
        assertEquals(4, TranslationTuning.clamp(null, 4, 1, 16));
        assertEquals(1, TranslationTuning.clamp("1", 4, 1, 16));
        assertEquals(16, TranslationTuning.clamp("16", 4, 1, 16));
        assertEquals(8, TranslationTuning.clamp(" 8 ", 8, 1, 16));
        assertEquals(0, TranslationTuning.clamp("-1", 30, 0, 500));
        assertEquals(500, TranslationTuning.clamp("501", 30, 0, 500));
        assertEquals(30, TranslationTuning.clamp("", 30, 0, 500));

        // The tuning constructor clamps as well, and 500 is the largest window a tuning can hold:
        // asking for more silently yields a shorter wait, so that boundary is pinned here.
        assertEquals(16, new TranslationTuning(99, 99, 99).workers());
        assertEquals(16, new TranslationTuning(99, 99, 99).batchSize());
        assertEquals(99, new TranslationTuning(99, 99, 99).batchWindowMillis());
        assertEquals(1, new TranslationTuning(0, 0, -5).workers());
        assertEquals(1, new TranslationTuning(0, 0, -5).batchSize());
        assertEquals(0, new TranslationTuning(0, 0, -5).batchWindowMillis());
        assertEquals(TranslationTuning.MAXIMUM_BATCH_WINDOW_MILLIS,
                new TranslationTuning(4, 8, 1200).batchWindowMillis());
        assertTrue(!new TranslationTuning(4, 1, 30).batching());
        assertTrue(new TranslationTuning(4, 2, 30).batching());

        // The shipped defaults have to stay exactly what they were before this became configurable.
        Properties shipped = new Properties();
        OnlineProviderConfig.applyDefaults(shipped);
        assertEquals("4", shipped.getProperty("translation-workers"));
        assertEquals("8", shipped.getProperty("batch-size"));
        assertEquals("30", shipped.getProperty("batch-window-ms"));

        OnlineProviderConfig defaults = OnlineProviderConfig.from(new Properties());
        assertEquals(4, defaults.translationWorkers());
        assertEquals(8, defaults.batchSize());
        assertEquals(30, defaults.batchWindowMillis());
        assertTrue(defaults.tuning().batching());

        Properties broken = new Properties();
        broken.setProperty("translation-workers", "lots");
        broken.setProperty("batch-size", "-3");
        broken.setProperty("batch-window-ms", "99999");
        OnlineProviderConfig clamped = OnlineProviderConfig.from(broken);
        assertEquals(4, clamped.translationWorkers());
        assertEquals(1, clamped.batchSize());
        assertEquals(500, clamped.batchWindowMillis());
        assertTrue(!clamped.tuning().batching());

        Properties blank = new Properties();
        blank.setProperty("translation-workers", "");
        blank.setProperty("batch-size", "   ");
        blank.setProperty("batch-window-ms", "");
        OnlineProviderConfig blankConfig = OnlineProviderConfig.from(blank);
        assertEquals(4, blankConfig.translationWorkers());
        assertEquals(8, blankConfig.batchSize());
        assertEquals(30, blankConfig.batchWindowMillis());

        // The settings round-trip through the whitelist, so a settings screen can write them.
        Properties roundTrip = new Properties();
        OnlineProviderConfig.applyDefaults(roundTrip);
        OnlineProviderConfig.applyTranslationTuning(roundTrip, 12, 2);
        OnlineProviderConfig reloaded = OnlineProviderConfig.from(roundTrip);
        assertEquals(12, reloaded.translationWorkers());
        assertEquals(2, reloaded.batchSize());
        // A value handed in out of range is clamped on the way out, not stored broken.
        Properties clampedWrite = new Properties();
        OnlineProviderConfig.applyDefaults(clampedWrite);
        OnlineProviderConfig.applyTranslationTuning(clampedWrite, 99, -5);
        OnlineProviderConfig rewritten = OnlineProviderConfig.from(clampedWrite);
        assertEquals(16, rewritten.translationWorkers());
        assertEquals(1, rewritten.batchSize());
    }

    /**
     * The throughput settings must not reach the prompt signature.
     *
     * <p>{@code TranslationPrompt.Settings.signature()} is part of the translation cache key, so a
     * setting that does not change the prompt must not be able to change it: otherwise every cache
     * entry would be invalidated by moving a slider.
     */
    private static void keepsTheCacheKeyIndependentOfTheThroughputSettings() {
        TranslationPrompt.Settings standard =
                new TranslationPrompt.Settings(TranslationQuality.DEFAULT, "");
        assertEquals("", standard.signature());
        // The signature is pinned character for character so an accidental extra field is caught.
        TranslationPrompt.Settings high =
                new TranslationPrompt.Settings(TranslationQuality.HIGH, "abc");
        assertEquals("q=" + TranslationQuality.HIGH.configName() + ";p=3:"
                + Integer.toHexString("abc".hashCode()), high.signature());

        Properties fast = new Properties();
        fast.setProperty("translation-workers", "16");
        fast.setProperty("batch-size", "1");
        fast.setProperty("batch-window-ms", "0");
        Properties slow = new Properties();
        slow.setProperty("translation-workers", "1");
        slow.setProperty("batch-size", "16");
        slow.setProperty("batch-window-ms", "500");
        assertEquals(OnlineProviderConfig.from(fast).promptSettings().signature(),
                OnlineProviderConfig.from(slow).promptSettings().signature());
        assertEquals(standard.signature(),
                OnlineProviderConfig.from(fast).promptSettings().signature());
        assertEquals(TranslationPrompt.Settings.standard().signature(),
                OnlineProviderConfig.from(slow).promptSettings().signature());
    }

    /**
     * {@code batch-size = 1} turns batching off: two texts that arrive together still produce one
     * request each, and neither request is a JSON batch.
     */
    private static void doesNotBatchWhenTheBatchSizeIsOne() throws Exception {
        List<String> bodies = requestBodiesForTwoTexts(new TranslationTuning(4, 1, 300));
        assertEquals(2, bodies.size());
        for (String body : bodies) {
            String user = JsonStrings.readStringPath(body, "messages[1].content");
            assertTrue(!user.startsWith("{"));
            assertTrue(user.equals("Hello") || user.equals("Welcome back"));
        }
    }

    /**
     * {@code batch-window-ms = 0} does not wait: a lone text is sent immediately instead of parking
     * its worker in the collection window.
     *
     * <p>The window is compared against itself rather than against a fixed budget, so a slow runner
     * cannot make this flaky. 500 is the documented maximum, so it is also the largest wait the
     * tuning can actually produce.
     */
    private static void skipsTheCollectionWaitWhenTheWindowIsZero() throws Exception {
        long immediate = millisForOneRequest(new TranslationTuning(4, 8, 0));
        long waiting = millisForOneRequest(new TranslationTuning(
                4, 8, TranslationTuning.MAXIMUM_BATCH_WINDOW_MILLIS));
        assertTrue(waiting >= 400L);
        assertTrue(immediate < waiting - 200L);
    }

    /** Wall-clock milliseconds one lone request takes under the given tuning. */
    private static long millisForOneRequest(TranslationTuning tuning) throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(15000);
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                readRequest(socket.getInputStream(), "POST /v1/chat/completions HTTP/1.");
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-window");
        serverThread.setDaemon(true);
        serverThread.start();
        long startedAt = System.nanoTime();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-model", "openai-compatible", new HttpJsonClient(5000, 120000),
                    TranslationPrompt.Settings.standard(), tuning);
            assertEquals("你好", provider.translate(new TranslationRequest(
                    "Hello", "auto", "zh-TW", TextKind.CHAT)));
        } finally {
            server.close();
            serverThread.join(15000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local window test server failed", serverFailure.get());
        }
        return (System.nanoTime() - startedAt) / 1_000_000L;
    }

    /** Bodies of the requests two simultaneous texts produce under the given tuning. */
    private static List<String> requestBodiesForTwoTexts(TranslationTuning tuning) throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(15000);
        final List<String> bodies = Collections.synchronizedList(new ArrayList<String>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try {
                for (int index = 0; index < 2; index++) {
                    try (Socket socket = server.accept()) {
                        HttpRequest request = readRequest(socket.getInputStream(),
                                "POST /v1/chat/completions HTTP/1.");
                        bodies.add(request.body);
                        writeResponse(socket.getOutputStream(), 200,
                                "{\"choices\":[{\"message\":{\"content\":\"ok\"}}]}");
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-no-batch");
        serverThread.setDaemon(true);
        serverThread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-model", "openai-compatible", new HttpJsonClient(5000, 120000),
                    TranslationPrompt.Settings.standard(), tuning);
            AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
            Thread one = new Thread(() -> {
                try {
                    provider.translate(new TranslationRequest(
                            "Hello", "auto", "zh-TW", TextKind.CHAT));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-no-batch-one");
            Thread two = new Thread(() -> {
                try {
                    provider.translate(new TranslationRequest(
                            "Welcome back", "auto", "zh-TW", TextKind.CHAT));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-no-batch-two");
            one.setDaemon(true);
            two.setDaemon(true);
            one.start();
            two.start();
            one.join(15000);
            two.join(15000);
            if (failure.get() != null) {
                throw new AssertionError("Non-batched translation failed", failure.get());
            }
        } finally {
            server.close();
            serverThread.join(15000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local no-batch test server failed", serverFailure.get());
        }
        return new ArrayList<String>(bodies);
    }

    private static HttpRequest readRequest(InputStream input, String expectedRequestLinePrefix)
            throws IOException {
        String requestLine = readAsciiLine(input);
        assertTrue(requestLine.startsWith(expectedRequestLinePrefix));
        Map<String, String> headers = new LinkedHashMap<String, String>();
        String line;
        while (!(line = readAsciiLine(input)).isEmpty()) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                headers.put(line.substring(0, colon).trim().toLowerCase(java.util.Locale.ROOT),
                        line.substring(colon + 1).trim());
            }
        }
        int length = Integer.parseInt(headers.get("content-length"));
        byte[] body = new byte[length];
        int offset = 0;
        while (offset < body.length) {
            int count = input.read(body, offset, body.length - offset);
            if (count < 0) throw new IOException("Unexpected end of HTTP request body");
            offset += count;
        }
        return new HttpRequest(requestLine, headers, new String(body, StandardCharsets.UTF_8));
    }

    private static HttpRequest readRequest(InputStream input) throws IOException {
        return readRequest(input, "PUT /translate HTTP/1.");
    }

    private static String readAsciiLine(InputStream input) throws IOException {
        ByteArrayOutputStream line = new ByteArrayOutputStream();
        int value;
        while ((value = input.read()) >= 0) {
            if (value == '\n') break;
            if (value != '\r') line.write(value);
        }
        if (value < 0 && line.size() == 0) throw new IOException("Unexpected end of HTTP headers");
        return new String(line.toByteArray(), StandardCharsets.US_ASCII);
    }

    private static void writeResponse(OutputStream output, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String head = "HTTP/1.1 " + status + (status == 200 ? " OK" : " Too Many Requests") + "\r\n"
                + "Content-Type: application/json\r\nContent-Length: " + bytes.length
                + "\r\nConnection: close\r\n\r\n";
        output.write(head.getBytes(StandardCharsets.US_ASCII));
        output.write(bytes);
        output.flush();
    }

    private static final class HttpRequest {
        private final String requestLine;
        private final Map<String, String> headers;
        private final String body;

        private HttpRequest(String requestLine, Map<String, String> headers, String body) {
            this.requestLine = requestLine;
            this.headers = headers;
            this.body = body;
        }
    }

    private static void createsEveryConfiguredProviderWithoutNetworkTraffic() throws Exception {
        Properties values = new Properties();
        OnlineProviderConfig.applyDefaults(values);
        values.setProperty("baidu-app-id", "id");
        values.setProperty("baidu-secret", "secret");
        values.setProperty("tencent-tmt-secret-id", "id");
        values.setProperty("tencent-tmt-secret-key", "secret");
        values.setProperty("tencent-secret-id", "id");
        values.setProperty("tencent-secret-key", "secret");
        values.setProperty("aliyun-access-key-id", "id");
        values.setProperty("aliyun-access-key-secret", "secret");
        values.setProperty("youdao-app-key", "id");
        values.setProperty("youdao-secret", "secret");
        values.setProperty("volcengine-access-key", "id");
        values.setProperty("volcengine-secret-key", "secret");
        values.setProperty("iflytek-app-id", "id");
        values.setProperty("iflytek-api-key", "key");
        values.setProperty("iflytek-api-secret", "secret");
        values.setProperty("huawei-project-id", "project");
        values.setProperty("huawei-auth-token", "token");
        values.setProperty("deepseek-api-key", "key");
        values.setProperty("dashscope-api-key", "key");
        values.setProperty("volcengine-ark-api-key", "key");
        values.setProperty("volcengine-ark-model", "endpoint-model-id");
        values.setProperty("zhipu-api-key", "key");
        OnlineProviderConfig config = OnlineProviderConfig.from(values);
        String[] providers = {
                "libretranslate", "baidu", "tencent-tmt", "tencent-hunyuan", "aliyun-mt",
                "youdao", "volcengine-mt", "iflytek-niutrans", "huawei-cloud-mt", "deepseek",
                "dashscope", "volcengine-ark", "zhipu", "openai-compatible", "custom-http-json"
        };
        for (String name : providers) {
            TranslationProvider provider = config.create(name);
            assertTrue(provider.id() != null && !provider.id().isEmpty());
            if (provider instanceof AutoCloseable) {
                ((AutoCloseable) provider).close();
            }
        }
        assertThrows(() -> OnlineProviderConfig.from(new Properties()).create("baidu"));
    }

    /** The settings screen is built from this table, so it has to agree with what create() reads. */
    private static void namesTheFieldsEveryProviderReads() throws Exception {
        Properties defaults = new Properties();
        OnlineProviderConfig.applyDefaults(defaults);
        for (ServiceField field : ServiceField.all()) {
            if (!defaults.containsKey(field.key())) {
                throw new AssertionError("Unknown configuration key " + field.key());
            }
            assertTrue((field.vendorName() == null) != (field.labelKey() == null));
            if (field.kind() == ServiceField.Kind.CHOICE) {
                assertTrue(Arrays.asList(field.options()).contains(defaults.getProperty(field.key())));
            }
            assertTrue(defaults.getProperty(field.key()).length() <= field.maxLength());
        }
        for (String provider : TranslationProviderCatalog.values()) {
            List<ServiceField> fields = ServiceField.of(provider);
            assertEquals("offline".equals(provider), fields.isEmpty());
            if (fields.isEmpty()) {
                continue;
            }
            Properties filled = new Properties();
            filled.putAll(defaults);
            for (ServiceField field : fields) {
                if (field.required() && filled.getProperty(field.key()).isEmpty()) {
                    filled.setProperty(field.key(), "value");
                }
            }
            closeAfterCreating(filled, provider);
            for (ServiceField field : fields) {
                if (field.kind() == ServiceField.Kind.CHOICE) {
                    continue;
                }
                Properties blank = new Properties();
                blank.putAll(filled);
                blank.setProperty(field.key(), "");
                if (!field.required()) {
                    closeAfterCreating(blank, provider);
                } else if (!"azure-openai".equals(provider) && !"custom-api-content-type".equals(field.key())) {
                    // Those only find out from the service that something is absent.
                    try {
                        closeAfterCreating(blank, provider);
                    } catch (IllegalArgumentException expected) {
                        continue;
                    }
                    throw new AssertionError(provider + " starts without " + field.key());
                }
            }
        }
        assertTrue(ServiceField.of("unknown").isEmpty());
        assertTrue(ServiceField.of(null).isEmpty());
    }

    private static void createsTheServicesThePlayerAdds() throws Exception {
        Properties values = new Properties();
        values.setProperty("custom-service-2-name", "Private relay");
        values.setProperty("custom-service-2-protocol", "anthropic");
        values.setProperty("custom-service-2-endpoint", "https://relay.example.com");
        values.setProperty("custom-service-2-api-key", "key");
        values.setProperty("custom-service-2-model", "model");
        values.setProperty("custom-service-10-protocol", "gemini");
        values.setProperty("custom-service-10-api-key", "key");
        values.setProperty("custom-service-10-model", "model");
        values.setProperty("custom-service-11-endpoint", "http://127.0.0.1:11434/v1");
        values.setProperty("custom-service-11-model", "model");
        // Emptied values are how a service is deleted, and anything else of that name is not ours.
        values.setProperty("custom-service-3-name", " ");
        values.setProperty("custom-service-0-name", "zero");
        values.setProperty("custom-service-4-other", "value");
        OnlineProviderConfig config = OnlineProviderConfig.from(values);
        Properties written = new Properties();
        config.writeTo(written);
        assertEquals(Arrays.asList("custom-service-2", "custom-service-10", "custom-service-11"),
                CustomService.ids(written.stringPropertyNames()));
        assertEquals("Private relay", config.serviceValues().get("custom-service-2-name"));
        for (String key : new String[] {"custom-service-3-name", "custom-service-0-name", "custom-service-4-other"}) {
            assertTrue(!written.containsKey(key));
        }
        String[][] expected = {{"custom-service-2", "claude"}, {"custom-service-10", "gemini"},
                {"custom-service-11", "openai-compatible"}};
        for (String[] service : expected) {
            TranslationProvider provider = config.create(service[0]);
            assertTrue(provider.id().startsWith(service[1]));
            assertTrue(!provider.id().contains("Private relay"));
            if (provider instanceof AutoCloseable) {
                ((AutoCloseable) provider).close();
            }
        }
        assertThrows(() -> config.create("custom-service-3"));
        assertEquals("custom-service-1", CustomService.free(Arrays.asList("custom-service-2")));
        assertEquals("custom-service-3", CustomService.free(Arrays.asList("custom-service-1", "custom-service-2")));
        assertEquals(12, CustomService.number(" Custom-Service-12 "));
        assertEquals(0, CustomService.number("custom-http-json"));
        assertTrue(!CustomService.isId("custom-service-01") && !CustomService.isId("custom-service-1-name"));
        assertTrue(TranslationProviderCatalog.usesPrompt("custom-service-1"));
        assertEquals(CustomService.Protocol.OPENAI, CustomService.Protocol.fromConfig("unknown"));
    }

    private static void completesTheAddressesOfRelays() {
        assertEquals(ClaudeTranslationProvider.DEFAULT_ENDPOINT, ClaudeTranslationProvider.normalizeEndpoint(" "));
        for (String address : new String[] {"https://relay.example.com", "https://relay.example.com/",
                "https://relay.example.com/v1", "https://relay.example.com/v1/messages"}) {
            assertEquals("https://relay.example.com/v1/messages", ClaudeTranslationProvider.normalizeEndpoint(address));
        }
        assertEquals("https://relay.example.com/claude",
                ClaudeTranslationProvider.normalizeEndpoint("https://relay.example.com/claude"));
    }

    private static void managesTheOfflineModelsOnDisk() throws Exception {
        Path root = Files.createTempDirectory("offline-model-files");
        final OfflineModel model = OfflineModel.QUALITY;
        final Path partial = model.file(root).resolveSibling(model.modelFile() + ".part");
        final java.util.concurrent.CountDownLatch started = new java.util.concurrent.CountDownLatch(1);
        final AtomicInteger runs = new AtomicInteger();
        OfflineModelFiles files = new OfflineModelFiles(root, (wanted, progress, cancelled) -> {
            assertEquals(model, wanted);
            if (runs.incrementAndGet() > 1) {
                throw new IOException("mirror down");
            }
            Files.createDirectories(partial.getParent());
            Files.write(partial, new byte[] {1, 2, 3});
            progress.onProgress(3L, model.expectedBytes());
            started.countDown();
            while (!cancelled.isCancelled()) {
                Thread.sleep(5L);
            }
            throw new InterruptedException();
        });
        try {
            assertEquals(OfflineModelFiles.State.ABSENT, files.state(model));
            files.download(model);
            files.download(model);
            assertTrue(started.await(10L, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(OfflineModelFiles.State.DOWNLOADING, files.state(model));
            assertEquals(3L, files.bytes(model));
            assertEquals(OfflineModelFiles.State.ABSENT, files.state(OfflineModel.LITE));
            assertTrue(!files.delete(model));
            // Whoever opens the screen next, and the engine, see the same download.
            assertEquals(OfflineModelFiles.State.DOWNLOADING, new OfflineModelFiles(root).state(model));
            assertTrue(OfflineModelFiles.downloading(model.file(root.toAbsolutePath().normalize())));
            files.cancel(model);
            waitForTheDownload(files, model);
            assertEquals(1, runs.get());
            assertEquals("", files.failure(model));
            assertEquals(OfflineModelFiles.State.PARTIAL, files.state(model));
            assertEquals(3L, files.bytes(model));

            files.download(model);
            waitForTheDownload(files, model);
            assertEquals("mirror down", files.failure(model));
            assertTrue(files.delete(model));
            assertEquals("", files.failure(model));
            assertEquals(OfflineModelFiles.State.ABSENT, files.state(model));
            assertTrue(!Files.exists(partial));
            assertTrue(Files.isDirectory(files.folder()));
            sharesTheDownloadOfTheEngine(files, model, model.file(root.toAbsolutePath().normalize()));
        } finally {
            Files.deleteIfExists(partial);
            Files.deleteIfExists(partial.getParent());
            Files.deleteIfExists(root.resolve(OfflineModel.DIRECTORY));
            Files.deleteIfExists(root);
        }
    }

    private static void measuresTheSpeedOfADownload() {
        final long second = 1_000_000_000L;
        // An arbitrary origin that may be negative, and a part an earlier download left.
        long start = -3L * second;
        TransferRate rate = new TransferRate();
        assertEquals(TransferRate.UNKNOWN, rate.bytesPerSecond(start));
        for (int tenth = 0; tenth <= 100; tenth++) {
            rate.record(start + tenth * second / 10L, 500_000_000L + tenth * 200_000L);
            if (tenth == 5) {
                assertEquals(TransferRate.UNKNOWN, rate.bytesPerSecond(start + second / 2L));
            }
        }
        long now = start + 10L * second;
        assertEquals(2_000_000L, rate.bytesPerSecond(now));
        // Steady for half a second, then falling while nothing arrives.
        assertEquals(2_000_000L, rate.bytesPerSecond(now + second / 4L));
        long falling = rate.bytesPerSecond(now + 2L * second);
        assertTrue(falling > 0L && falling < 2_000_000L);
        assertEquals(0L, rate.bytesPerSecond(now + 6L * second));
        // A source that starts over is not a download with a negative speed.
        rate.record(now + 7L * second, 0L);
        assertEquals(TransferRate.UNKNOWN, rate.bytesPerSecond(now + 7L * second));
        rate.record(now + 9L * second, 600_000L);
        assertEquals(300_000L, rate.bytesPerSecond(now + 9L * second));
    }

    /** The card used to offer a download while the engine was fetching the same file. */
    private static void sharesTheDownloadOfTheEngine(final OfflineModelFiles files, final OfflineModel model,
            Path file) throws Exception {
        final AtomicInteger seen = new AtomicInteger();
        final OfflineModelFiles.Fetch untilStopped = (progress, cancelled) -> {
            progress.onProgress(5L, model.expectedBytes());
            assertEquals(OfflineModelFiles.State.DOWNLOADING, files.state(model));
            assertEquals(5L, files.bytes(model));
            // A second one would only be refused by the lock on the file.
            files.download(model);
            assertEquals("", files.failure(model));
            files.cancel(model);
            assertTrue(files.stopping(model));
            assertTrue(cancelled.isCancelled());
            throw new InterruptedException();
        };
        assertTrue(!OfflineModelFiles.downloadForEngine(file, (done, total) -> seen.addAndGet((int) done),
                () -> false, untilStopped));
        assertEquals(5, seen.get());
        assertTrue(OfflineModelFiles.stopped(file));
        assertTrue(!OfflineModelFiles.downloading(file));

        // Going on clears that, and an engine that is closed meanwhile did not stop anything.
        boolean interrupted = false;
        try {
            OfflineModelFiles.downloadForEngine(file, (done, total) -> { }, () -> true, (progress, cancelled) -> {
                assertTrue(cancelled.isCancelled());
                throw new InterruptedException();
            });
        } catch (InterruptedException superseded) {
            interrupted = true;
        }
        assertTrue(interrupted);
        assertTrue(!OfflineModelFiles.stopped(file));
        assertTrue(OfflineModelFiles.downloadForEngine(file, (done, total) -> { }, () -> false,
                (progress, cancelled) -> { }));
        assertTrue(!OfflineModelFiles.downloading(file));
    }

    private static void waitForTheDownload(OfflineModelFiles files, OfflineModel model) throws Exception {
        for (int attempt = 0; attempt < 2000; attempt++) {
            if (files.state(model) != OfflineModelFiles.State.DOWNLOADING) {
                return;
            }
            Thread.sleep(5L);
        }
        throw new AssertionError("The download did not end");
    }

    private static void closeAfterCreating(Properties values, String name) throws Exception {
        TranslationProvider provider = OnlineProviderConfig.from(values).create(name);
        if (provider instanceof AutoCloseable) {
            ((AutoCloseable) provider).close();
        }
    }

    private static void cyclesTheCompleteProviderCatalog() {
        String provider = "offline";
        int count = 0;
        do {
            assertTrue(!TranslationProviderCatalog.displayName(provider).isEmpty());
            provider = TranslationProviderCatalog.next(provider);
            count++;
        } while (!"offline".equals(provider) && count < 100);
        // 16 historical providers plus Azure OpenAI, DeepL, Gemini and Claude.
        assertEquals(20, count);
    }

    private static void keepsLlmEditorCredentialsProviderSpecific() {
        Properties values = new Properties();
        OnlineProviderConfig.applyDefaults(values);
        OnlineProviderConfig.applyLlmEditorSettings(
                values, "deepseek", "https://deepseek.example/chat", "deepseek-secret", "deepseek-model");
        OnlineProviderConfig.applyLlmEditorSettings(
                values, "dashscope", "https://dashscope.example/chat", "dashscope-secret", "qwen-model");
        OnlineProviderConfig config = OnlineProviderConfig.from(values);
        OnlineProviderConfig.LlmEditorSettings deepseek = config.llmEditorSettings("deepseek");
        OnlineProviderConfig.LlmEditorSettings dashscope = config.llmEditorSettings("dashscope");
        assertEquals("https://deepseek.example/chat", deepseek.endpoint());
        assertEquals("deepseek-secret", deepseek.apiKey());
        assertEquals("deepseek-model", deepseek.model());
        assertEquals("https://dashscope.example/chat", dashscope.endpoint());
        assertEquals("dashscope-secret", dashscope.apiKey());
        assertEquals("qwen-model", dashscope.model());
        assertTrue(TranslationProviderCatalog.usesLlmEditor("deepseek"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("dashscope"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("volcengine-ark"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("zhipu"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("openai-compatible"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("azure-openai"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("deepl"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("gemini"));
        assertTrue(TranslationProviderCatalog.usesLlmEditor("claude"));
        assertFalse(TranslationProviderCatalog.usesLlmEditor("offline"));
    }

    private static void doesNotLeakVolcengineSecretsIntoHeaders() {
        Map<String, String> headers = VolcengineV4Signer.headers(
                "ACCESS", "TOP-SECRET", "translate.volcengineapi.com", "cn-north-1", "translate",
                "Action=TranslateText&Version=2020-06-01", "{}", "20260813T120000Z");
        String authorization = headers.get("Authorization");
        assertTrue(authorization.startsWith("HMAC-SHA256 Credential=ACCESS/20260813/cn-north-1/translate/request"));
        assertFalse(authorization.contains("TOP-SECRET"));
        assertEquals(64, headers.get("X-Content-Sha256").length());
    }

    /**
     * The default quality mode must reproduce the historical prompt character for character. The
     * setting exists to add modes, not to change what an existing configuration already sends.
     */
    private static void keepsTheStandardPromptCharacterForCharacter() {
        TranslationRequest single = new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT);
        assertEquals(
                "You are a professional Minecraft game-localization translator. "
                        + "Translate the user text to Traditional Chinese (Taiwan, zh-TW). "
                        + "Use Traditional Chinese characters. Reply with only the translation, "
                        + "without quotes, labels, notes, or explanations. Preserve punctuation, "
                        + "whitespace, URLs, usernames, placeholders, and Minecraft formatting markers.",
                TranslationPrompt.single(TranslationPrompt.Settings.standard(), single));
        TranslationRequest multi = new TranslationRequest(
                "Hello\nWelcome back", "auto", "zh-TW", TextKind.CHAT);
        assertTrue(TranslationPrompt.single(TranslationPrompt.Settings.standard(), multi)
                .endsWith(" Keep exactly the same number and order of lines."));
        assertEquals(
                "You are a professional Minecraft game-localization translator. "
                        + "Translate every value of the user JSON object to Traditional Chinese "
                        + "(Taiwan, zh-TW). Use Traditional Chinese characters. Reply with one JSON "
                        + "object, for example {\"1\": \"translation of value 1\", \"2\": "
                        + "\"translation of value 2\"}: each key is the same line number as the user "
                        + "object, written as a string, and each value is the translation of that "
                        + "line. Every key of the user object must appear exactly once, with no extra "
                        + "keys and no missing keys. Write a line break inside a translation as \\n. "
                        + "Preserve punctuation, whitespace, URLs, usernames, placeholders and "
                        + "Minecraft formatting markers. Reply with only the JSON object, without "
                        + "quotes around it, labels, notes or explanations.",
                TranslationPrompt.batch(TranslationPrompt.Settings.standard(), multi));
        // A default configuration must not perturb the provider id either: the coordinator derives
        // its cache key from it, so changing it would invalidate every user's cache on upgrade.
        assertEquals("", TranslationPrompt.Settings.standard().signature());
        assertTrue(TranslationPrompt.Settings.standard().isDefault());
    }

    /** The three modes must be distinct, ordered by strictness, and each keep the output contract. */
    private static void separatesTheQualityModes() {
        assertEquals(TranslationQuality.STANDARD, TranslationQuality.fromConfig("STANDARD"));
        assertEquals(TranslationQuality.HIGH, TranslationQuality.fromConfig(" high "));
        assertEquals(TranslationQuality.DEFAULT, TranslationQuality.fromConfig("turbo"));
        assertEquals(TranslationQuality.DEFAULT, TranslationQuality.fromConfig(null));
        assertEquals(TranslationQuality.HIGH, TranslationQuality.STANDARD.next());
        assertEquals(TranslationQuality.FAST, TranslationQuality.HIGH.next());
        assertEquals(TranslationQuality.STANDARD, TranslationQuality.FAST.next());

        TranslationRequest request = new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT);
        String fast = TranslationPrompt.single(
                new TranslationPrompt.Settings(TranslationQuality.FAST, ""), request);
        String standard = TranslationPrompt.single(
                new TranslationPrompt.Settings(TranslationQuality.STANDARD, ""), request);
        String high = TranslationPrompt.single(
                new TranslationPrompt.Settings(TranslationQuality.HIGH, ""), request);
        assertTrue(fast.length() < standard.length());
        assertTrue(standard.length() < high.length());
        assertTrue(high.contains("Preserve the tone, register and terminology of the original"));
        assertTrue(high.contains("Do not add, remove, reorder or summarize any meaning"));
        // Every mode still demands the translation alone, which is what ProtectedText relies on.
        for (String prompt : Arrays.asList(fast, standard, high)) {
            assertTrue(prompt.contains("only the translation"));
            assertTrue(prompt.contains("Traditional Chinese (Taiwan, zh-TW)"));
        }
    }

    /**
     * A non-default quality mode must change the system message and nothing else: the temperature,
     * the completion budget and the streaming flag are the same bytes the default sends.
     */
    private static void changesOnlyThePromptWhenTheQualityModeChanges() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        final List<String> bodies = Collections.synchronizedList(new ArrayList<String>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 2; index++) {
                    try (Socket socket = server.accept()) {
                        bodies.add(readRequest(socket.getInputStream(),
                                "POST /v1/chat/completions HTTP/1.").body);
                        writeResponse(socket.getOutputStream(), 200,
                                "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-quality");
        thread.setDaemon(true);
        thread.start();
        try {
            String endpoint = "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions";
            OpenAiChatTranslationProvider standard = new OpenAiChatTranslationProvider(
                    endpoint, "", "quality-model", "openai-compatible");
            OpenAiChatTranslationProvider high = new OpenAiChatTranslationProvider(
                    endpoint, "", "quality-model", "openai-compatible",
                    new TranslationPrompt.Settings(TranslationQuality.HIGH, ""));
            assertEquals("你好", standard.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            assertEquals("你好", high.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            // The id names the endpoint as well as the model (@<endpoint digest>), so two hosts that
            // serve the same model name cannot share cached translations; the readable prefix is
            // unchanged.
            assertTrue(standard.id().startsWith("openai-compatible:quality-model@"));
            assertFalse(standard.id().equals(high.id()));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local quality-mode test server failed", serverFailure.get());
        }
        assertEquals(2, bodies.size());
        String standardSystem = JsonStrings.readStringPath(bodies.get(0), "messages[0].content");
        String highSystem = JsonStrings.readStringPath(bodies.get(1), "messages[0].content");
        assertFalse(standardSystem.equals(highSystem));
        assertTrue(highSystem.contains("Preserve the tone, register and terminology"));
        for (String body : bodies) {
            assertTrue(body.contains("\"temperature\":0,"));
            assertTrue(body.contains("\"max_tokens\":512"));
            assertTrue(body.contains("\"stream\":false"));
        }
    }

    /** The batch path builds its own prompt, so the quality mode has to reach it too. */
    private static void appliesTheQualityModeToTheBatchPrompt() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread serverThread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                body.set(readRequest(socket.getInputStream(),
                        "POST /v1/chat/completions HTTP/1.").body);
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":\"1. 你好\\n2. 歡迎回來\"}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-batch-quality");
        serverThread.setDaemon(true);
        serverThread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "batch-quality-model", "openai-compatible",
                    new TranslationPrompt.Settings(TranslationQuality.HIGH, ""));
            provider.setBatchWindowMillis(300L);
            AtomicReference<String> first = new AtomicReference<String>();
            AtomicReference<String> second = new AtomicReference<String>();
            AtomicReference<Throwable> failure = new AtomicReference<Throwable>();
            Thread one = new Thread(() -> {
                try {
                    first.set(provider.translate(new TranslationRequest(
                            "Hello", "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-batch-quality-one");
            Thread two = new Thread(() -> {
                try {
                    second.set(provider.translate(new TranslationRequest(
                            "Welcome back", "auto", "zh-TW", TextKind.CHAT)));
                } catch (Throwable problem) {
                    failure.compareAndSet(null, problem);
                }
            }, "provider-self-test-batch-quality-two");
            one.setDaemon(true);
            two.setDaemon(true);
            one.start();
            two.start();
            one.join(5000);
            two.join(5000);
            if (failure.get() != null) {
                throw new AssertionError("Batched quality-mode translation failed", failure.get());
            }
            // Same ordering caveat as batchesNearbyTextsIntoOneRequest: the reply line that
            // belongs to each caller depends on which thread reached the batch first.
            List<String> got = Arrays.asList(first.get(), second.get());
            assertTrue(got.contains("你好"));
            assertTrue(got.contains("歡迎回來"));
            // The request is one JSON object keyed by line number, so the order of the entries
            // follows the order in which the two threads reached the batch.
            String user = JsonStrings.readStringPath(body.get(), "messages[1].content");
            assertTrue(user.startsWith("{") && user.endsWith("}"));
            assertTrue(user.contains("\"Hello\""));
            assertTrue(user.contains("\"Welcome back\""));
            assertTrue(user.contains("\"1\":") && user.contains("\"2\":"));
            assertTrue(body.get().contains("\"response_format\":{\"type\":\"json_object\"}"));
        } finally {
            server.close();
            serverThread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local batch quality test server failed", serverFailure.get());
        }
        String system = JsonStrings.readStringPath(body.get(), "messages[0].content");
        assertTrue(system.contains("Preserve the tone, register and terminology"));
        assertTrue(system.contains("Reply with one JSON object"));
        // The batch request asks the endpoint for a JSON object as well, instead of relying on the
        // prompt alone.
        assertTrue(body.get().contains("\"response_format\":{\"type\":\"json_object\"}"));
    }

    /**
     * The quality key must survive the platform configuration round trip, and a settings screen
     * holding an older snapshot must not be able to write a stale value back over a newer one.
     */
    private static void roundTripsTheQualitySetting() throws Exception {
        Properties values = new Properties();
        OnlineProviderConfig.applyDefaults(values);
        assertEquals(TranslationQuality.STANDARD,
                OnlineProviderConfig.from(values).translationQuality());
        values.setProperty("translation-quality", "high");
        assertEquals(TranslationQuality.HIGH,
                OnlineProviderConfig.from(values).translationQuality());
        // A configuration written by a newer build, or a typo, must not stop the mod from starting.
        values.setProperty("translation-quality", "turbo");
        assertEquals(TranslationQuality.DEFAULT,
                OnlineProviderConfig.from(values).translationQuality());

        Properties written = new Properties();
        OnlineProviderConfig.applyPromptSettings(written, TranslationQuality.HIGH, "");
        assertEquals("high", written.getProperty("translation-quality"));
        assertEquals(TranslationQuality.HIGH,
                OnlineProviderConfig.from(written).translationQuality());

        Path file = Files.createTempFile("universal-translator-quality", ".properties");
        try {
            Properties onDisk = new Properties();
            onDisk.setProperty("translation-quality", "high");
            onDisk.setProperty("target-language", "zh-TW");
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                onDisk.store(writer, "test");
            }
            Properties stale = new Properties();
            stale.setProperty("translation-quality", "fast");
            stale.setProperty("target-language", "en");
            OnlineProviderConfig.preservePromptSettings(file, stale);
            // Only the advanced keys are refreshed; the settings screen still owns the rest.
            assertEquals("high", stale.getProperty("translation-quality"));
            assertEquals("en", stale.getProperty("target-language"));
            // An unreadable file leaves the snapshot alone instead of failing the save.
            OnlineProviderConfig.preservePromptSettings(
                    file.resolveSibling("universal-translator-missing.properties"), stale);
            assertEquals("high", stale.getProperty("translation-quality"));
            OnlineProviderConfig.preservePromptSettings(null, stale);
            assertEquals("high", stale.getProperty("translation-quality"));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * The advanced keys are re-read from disk before every save so a stale settings snapshot cannot
     * undo a change made in the diagnostics panel. The exception is the save that is writing one of
     * them on purpose: it claims the key through {@code ownedKeys}, and the value on disk must then
     * lose instead of overwriting the new one.
     */
    private static void keepsThePromptKeysTheCallerWritesOnPurpose() throws Exception {
        Path file = Files.createTempFile("universal-translator-owned-keys", ".properties");
        try {
            Properties onDisk = new Properties();
            onDisk.setProperty("custom-system-prompt", "old prompt from disk");
            onDisk.setProperty("translation-quality", "high");
            onDisk.setProperty("target-language", "zh-TW");
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                onDisk.store(writer, "test");
            }

            // A save that is writing custom-system-prompt itself keeps the value it is writing.
            Properties claimed = new Properties();
            claimed.setProperty("custom-system-prompt", "new prompt");
            claimed.setProperty("translation-quality", "fast");
            claimed.setProperty("target-language", "en");
            OnlineProviderConfig.preservePromptSettings(
                    file, claimed, Collections.singleton("custom-system-prompt"));
            assertEquals("new prompt", claimed.getProperty("custom-system-prompt"));
            // Keys the caller did not claim are still refreshed from disk, which is the whole point
            // of the re-read: the settings screen owns them, so a stale snapshot must not win.
            assertEquals("high", claimed.getProperty("translation-quality"));
            // Keys outside the advanced set are never touched either way.
            assertEquals("en", claimed.getProperty("target-language"));

            // The same save without the claim is the stale-snapshot case: the disk value wins.
            Properties unclaimed = new Properties();
            unclaimed.setProperty("custom-system-prompt", "new prompt");
            OnlineProviderConfig.preservePromptSettings(file, unclaimed);
            assertEquals("old prompt from disk", unclaimed.getProperty("custom-system-prompt"));

            // A null claim set means "owns nothing", not "owns everything".
            Properties nullClaim = new Properties();
            nullClaim.setProperty("custom-system-prompt", "new prompt");
            OnlineProviderConfig.preservePromptSettings(file, nullClaim, null);
            assertEquals("old prompt from disk", nullClaim.getProperty("custom-system-prompt"));

            // promptKeys() is the whitelist a caller builds its claim from, so it has to agree.
            assertTrue(OnlineProviderConfig.promptKeys().contains("custom-system-prompt"));
            assertTrue(OnlineProviderConfig.promptKeys().contains("translation-quality"));
            assertFalse(OnlineProviderConfig.promptKeys().contains("target-language"));
        } finally {
            Files.deleteIfExists(file);
        }
    }

    /**
     * A non-empty custom prompt replaces the built-in one, but the two contracts the rest of the
     * pipeline depends on are appended whatever the user wrote: the model must answer with the
     * translation alone (or {@code ProtectedText} restoration breaks) and, on the batch path, must
     * answer with one JSON object keyed by the input line numbers (or the batch protocol breaks).
     */
    private static void replacesTheBuiltInPromptWithACustomOne() {
        TranslationRequest single = new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT);
        TranslationPrompt.Settings custom = new TranslationPrompt.Settings(
                TranslationQuality.STANDARD, "Translate to {target} for a Minecraft player.");
        String prompt = TranslationPrompt.single(custom, single);
        assertTrue(prompt.startsWith("Translate to 繁體中文 (zh-TW) for a Minecraft player."));
        assertFalse(prompt.contains("professional Minecraft game-localization translator"));
        assertTrue(prompt.contains("Reply with only the translation"));
        assertTrue(prompt.contains("Preserve punctuation"));

        TranslationRequest multi = new TranslationRequest("a\nb", "auto", "zh-TW", TextKind.CHAT);
        assertTrue(TranslationPrompt.single(custom, multi)
                .endsWith(" Keep exactly the same number and order of lines."));
        String batch = TranslationPrompt.batch(custom, multi);
        assertTrue(batch.startsWith("Translate to 繁體中文 (zh-TW) for a Minecraft player."));
        assertTrue(batch.contains(
                "Reply with one JSON object: each key is an input line number written as a string"));

        assertTrue(custom.hasCustomSystemPrompt());
        assertFalse(TranslationPrompt.Settings.standard().hasCustomSystemPrompt());
        // An all-whitespace value is not an override; it must leave the built-in prompt in place.
        TranslationPrompt.Settings blank = new TranslationPrompt.Settings(
                TranslationQuality.STANDARD, "   ");
        assertEquals("", blank.customSystemPrompt());
        assertFalse(blank.hasCustomSystemPrompt());
        assertEquals("", blank.signature());
        // A custom prompt has to move the cache key, or a later request would be served a
        // translation produced under the built-in instructions.
        assertFalse(custom.signature().isEmpty());
    }

    /** Every documented placeholder is expanded, and an unknown one is left untouched. */
    private static void expandsTheSupportedPlaceholders() {
        TranslationRequest request = new TranslationRequest(
                "Hello", "en", "zh-TW", TextKind.SCOREBOARD_LINE);
        TranslationPrompt.Settings custom = new TranslationPrompt.Settings(
                TranslationQuality.HIGH, "{source}->{target} kind={kind} mode={mode} unknown={nope}");
        String prompt = TranslationPrompt.single(custom, request);
        assertTrue(prompt.contains("English (en)->繁體中文 (zh-TW)"));
        assertTrue(prompt.contains("kind=SCOREBOARD_LINE"));
        assertTrue(prompt.contains("mode=high"));
        assertTrue(prompt.contains("unknown={nope}"));
        // An auto-detected source says so instead of naming a language.
        assertTrue(TranslationPrompt.single(custom, new TranslationRequest(
                "Hello", "auto", "en", TextKind.CHAT)).contains("auto-detect->English (en)"));
    }

    /** The in-game editor is single-line, so {@code \n} typed into it means a line break. */
    private static void acceptsEditorNewlineEscapes() {
        assertEquals("line one\nline two", TranslationPrompt.fromEditorText("line one\\nline two"));
        assertEquals("line one\\nline two", TranslationPrompt.toEditorText("line one\nline two"));
        assertEquals("", TranslationPrompt.fromEditorText(null));
        assertEquals("", TranslationPrompt.toEditorText(null));
        assertEquals("", TranslationPrompt.fromEditorText(""));
    }

    /**
     * The custom prompt must reach the wire with its line breaks intact, and the key must survive
     * the platform configuration round trip.
     */
    private static void sendsAndPersistsTheCustomPrompt() throws Exception {
        ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<String> body = new AtomicReference<String>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                body.set(readRequest(socket.getInputStream(),
                        "POST /v1/chat/completions HTTP/1.").body);
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-custom-prompt");
        thread.setDaemon(true);
        thread.start();
        try {
            OpenAiChatTranslationProvider provider = new OpenAiChatTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/chat/completions",
                    "", "custom-prompt-model", "openai-compatible",
                    new TranslationPrompt.Settings(
                            TranslationQuality.STANDARD, "Only {target} please.\nSecond line."));
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local custom-prompt test server failed", serverFailure.get());
        }
        String system = JsonStrings.readStringPath(body.get(), "messages[0].content");
        assertTrue(system.startsWith("Only 繁體中文 (zh-TW) please.\nSecond line."));
        assertTrue(system.contains("Reply with only the translation"));

        Properties values = new Properties();
        OnlineProviderConfig.applyDefaults(values);
        assertEquals("", OnlineProviderConfig.from(values).customSystemPrompt());
        OnlineProviderConfig.applyPromptSettings(
                values, TranslationQuality.HIGH, "Only {target} please.");
        OnlineProviderConfig stored = OnlineProviderConfig.from(values);
        assertEquals("Only {target} please.", stored.customSystemPrompt());
        assertEquals(TranslationQuality.HIGH, stored.translationQuality());
        assertTrue(TranslationPrompt.single(stored.promptSettings(),
                new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT))
                .startsWith("Only 繁體中文 (zh-TW) please. Reply with only the translation"));
    }

    /**
     * DeepL speaks a form rather than JSON, puts its credential in a {@code DeepL-Auth-Key}
     * Authorization header, upper-cases and regionalises {@code target_lang}, and omits
     * {@code source_lang} when the source is auto-detected.
     */
    private static void translatesThroughDeepL() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        final List<HttpRequest> requests = Collections.synchronizedList(new ArrayList<HttpRequest>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 2; index++) {
                    try (Socket socket = server.accept()) {
                        requests.add(readRequest(
                                socket.getInputStream(), "POST /v2/translate HTTP/1."));
                        if (index == 0) {
                            writeResponse(socket.getOutputStream(), 200,
                                    "{\"translations\":[{\"detected_source_language\":\"EN\","
                                            + "\"text\":\"你好\"}]}");
                        } else {
                            writeResponse(socket.getOutputStream(), 200,
                                    "{\"message\":\"Wrong endpoint. Use api-free.deepl.com\"}");
                        }
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-deepl");
        thread.setDaemon(true);
        thread.start();
        try {
            DeepLTranslationProvider provider = new DeepLTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v2/translate",
                    "deepl-secret", "latency_optimized", new HttpJsonClient(2000, 2000));
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            String failureMessage = "";
            try {
                provider.translate(new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT));
            } catch (Exception expected) {
                failureMessage = String.valueOf(expected.getMessage());
            }
            assertTrue(failureMessage.contains("DeepL reported: Wrong endpoint"));
            assertTrue(provider.id().startsWith("deepl:127.0.0.1"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local DeepL test server failed", serverFailure.get());
        }
        HttpRequest first = requests.get(0);
        assertEquals("DeepL-Auth-Key deepl-secret", first.headers.get("authorization"));
        assertEquals("application/x-www-form-urlencoded; charset=utf-8",
                first.headers.get("content-type"));
        assertTrue(first.body.contains("text=Hello"));
        assertTrue(first.body.contains("target_lang=ZH-HANT"));
        assertTrue(first.body.contains("model_type=latency_optimized"));
        // An auto-detected source is left out entirely: DeepL rejects the literal "auto".
        assertFalse(first.body.contains("source_lang"));
    }

    /**
     * Gemini addresses the model in the request path and the credential in {@code x-goog-api-key},
     * and an event-stream attempt that answers with an ordinary JSON document has to fall back to
     * the plain path instead of reporting a failure.
     */
    private static void translatesThroughGeminiAndFallsBackFromANonStreamingAnswer() throws Exception {
        ServerSocket server = new ServerSocket(0, 3, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        final List<HttpRequest> requests = Collections.synchronizedList(new ArrayList<HttpRequest>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 3; index++) {
                    try (Socket socket = server.accept()) {
                        requests.add(readRequest(socket.getInputStream(), "POST /v1beta/models/"));
                        // A relay that ignores the streaming form answers the stream request with a
                        // JSON document; the provider must recover rather than report a failure.
                        writeResponse(socket.getOutputStream(), 200,
                                "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"你\"},"
                                        + "{\"text\":\"好\"}]}}]}");
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-gemini");
        thread.setDaemon(true);
        thread.start();
        try {
            GeminiTranslationProvider provider = new GeminiTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1beta/models",
                    "gemini-secret", "gemini-test", new HttpJsonClient(2000, 2000),
                    TranslationPrompt.Settings.standard());
            PartialCollector collector = new PartialCollector();
            assertEquals("你好", provider.translateStreaming(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT), collector));
            assertEquals(Collections.singletonList("你好"), collector.snapshot());
            // The failed attempt is remembered, so the next call goes straight to the plain path.
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            assertTrue(provider.id().startsWith("gemini:gemini-test"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local Gemini test server failed", serverFailure.get());
        }
        assertEquals(3, requests.size());
        assertTrue(requests.get(0).requestLine.contains(
                "/v1beta/models/gemini-test:streamGenerateContent?alt=sse"));
        assertTrue(requests.get(1).requestLine.contains(
                "/v1beta/models/gemini-test:generateContent"));
        assertFalse(requests.get(1).requestLine.contains("streamGenerateContent"));
        assertEquals("gemini-secret", requests.get(0).headers.get("x-goog-api-key"));
        assertTrue(requests.get(0).body.contains("\"systemInstruction\":{\"parts\":[{\"text\":"));
        assertTrue(requests.get(0).body.contains("\"generationConfig\":{\"temperature\":0"));
        assertTrue(requests.get(0).body.contains("\"maxOutputTokens\":"));
        assertTrue(requests.get(0).body.contains("\"role\":\"user\""));
    }

    /**
     * Claude carries the credential in {@code x-api-key}, requires {@code anthropic-version}, keeps
     * the system prompt in its own top-level field, and answers with an array of content fragments.
     */
    private static void translatesThroughClaude() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        final List<HttpRequest> requests = Collections.synchronizedList(new ArrayList<HttpRequest>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 2; index++) {
                    try (Socket socket = server.accept()) {
                        requests.add(readRequest(
                                socket.getInputStream(), "POST /v1/messages HTTP/1."));
                        if (index == 0) {
                            writeResponse(socket.getOutputStream(), 200,
                                    "{\"content\":[{\"type\":\"text\",\"text\":\"你\"},"
                                            + "{\"type\":\"text\",\"text\":\"好\"}]}");
                        } else {
                            // Anthropic reports a bad key as an error object; the provider has to
                            // surface that sentence instead of "no translated content".
                            writeResponse(socket.getOutputStream(), 200,
                                    "{\"error\":{\"message\":\"invalid x-api-key\"}}");
                        }
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-claude");
        thread.setDaemon(true);
        thread.start();
        try {
            ClaudeTranslationProvider provider = new ClaudeTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort() + "/v1/messages",
                    "claude-secret", "claude-test", new HttpJsonClient(2000, 2000),
                    TranslationPrompt.Settings.standard());
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            String failureMessage = "";
            try {
                provider.translate(new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT));
            } catch (Exception expected) {
                failureMessage = String.valueOf(expected.getMessage());
            }
            assertTrue(failureMessage.contains("Claude reported: invalid x-api-key"));
            assertTrue(provider.id().startsWith("claude:claude-test"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local Claude test server failed", serverFailure.get());
        }
        HttpRequest first = requests.get(0);
        assertEquals("claude-secret", first.headers.get("x-api-key"));
        assertEquals(ClaudeTranslationProvider.API_VERSION, first.headers.get("anthropic-version"));
        assertFalse(first.headers.containsKey("authorization"));
        assertTrue(first.body.contains("\"model\":\"claude-test\""));
        assertTrue(first.body.contains("\"max_tokens\":"));
        assertTrue(first.body.contains("\"system\":"));
        // The system prompt must not be smuggled in as a message with role "system".
        assertFalse(first.body.contains("\"role\":\"system\""));
    }

    /**
     * Azure OpenAI addresses the deployment in the path, requires an {@code api-version} query, and
     * carries the credential in a bare {@code api-key} header rather than as a bearer token.
     */
    private static void translatesThroughAzureOpenAi() throws Exception {
        assertEquals(
                "https://resource.openai.azure.com/openai/deployments/dep/chat/completions"
                        + "?api-version=2024-10-21",
                AzureOpenAiTranslationProvider.compose(
                        "https://resource.openai.azure.com/", "dep", ""));
        // A complete deployment URL is kept as it is, and a version pinned there is respected.
        assertEquals(
                "https://resource.openai.azure.com/openai/deployments/dep/chat/completions"
                        + "?api-version=2025-01-01",
                AzureOpenAiTranslationProvider.compose(
                        "https://resource.openai.azure.com/openai/deployments/dep/chat/completions"
                                + "?api-version=2025-01-01",
                        "dep", "2024-10-21"));
        assertEquals(
                "https://resource.openai.azure.com/openai/deployments/dep/chat/completions"
                        + "?api-version=2024-10-21",
                AzureOpenAiTranslationProvider.compose(
                        "https://resource.openai.azure.com", "dep", null));

        ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        AtomicReference<HttpRequest> request = new AtomicReference<HttpRequest>();
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try (Socket socket = server.accept()) {
                request.set(readRequest(socket.getInputStream(), "POST /openai/deployments/"));
                writeResponse(socket.getOutputStream(), 200,
                        "{\"choices\":[{\"message\":{\"content\":\"你好\"}}]}");
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-azure");
        thread.setDaemon(true);
        thread.start();
        try {
            AzureOpenAiTranslationProvider provider = new AzureOpenAiTranslationProvider(
                    "http://127.0.0.1:" + server.getLocalPort(), "azure-secret", "my-deployment",
                    "2024-10-21", new HttpJsonClient(2000, 2000),
                    TranslationPrompt.Settings.standard());
            assertEquals("你好", provider.translate(
                    new TranslationRequest("Hello", "auto", "zh-TW", TextKind.CHAT)));
            assertTrue(provider.requestUrl().endsWith(
                    "/openai/deployments/my-deployment/chat/completions"
                            + "?api-version=2024-10-21"));
            assertTrue(provider.id().startsWith("azure-openai:my-deployment"));
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local Azure test server failed", serverFailure.get());
        }
        assertEquals("azure-secret", request.get().headers.get("api-key"));
        assertFalse(request.get().headers.containsKey("authorization"));
        assertTrue(request.get().body.contains("\"model\":\"my-deployment\""));
        assertTrue(request.get().body.contains("\"messages\":[{\"role\":\"system\""));
    }

    /**
     * The settings screens no longer probe every provider with an OpenAI chat request, so the
     * dispatcher has to build the right protocol for each family.
     */
    private static void dispatchesTheConnectionTestPerProtocol() throws Exception {
        ServerSocket server = new ServerSocket(0, 2, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(5000);
        final List<HttpRequest> requests = Collections.synchronizedList(new ArrayList<HttpRequest>());
        AtomicReference<Throwable> serverFailure = new AtomicReference<Throwable>();
        Thread thread = new Thread(() -> {
            try {
                for (int index = 0; index < 2; index++) {
                    try (Socket socket = server.accept()) {
                        requests.add(readRequest(socket.getInputStream(), "POST "));
                        if (index == 0) {
                            writeResponse(socket.getOutputStream(), 200,
                                    "{\"translations\":[{\"text\":\"ping\"}]}");
                        } else {
                            writeResponse(socket.getOutputStream(), 200,
                                    "{\"content\":[{\"type\":\"text\",\"text\":\"ping\"}]}");
                        }
                    }
                }
            } catch (Throwable failure) {
                serverFailure.set(failure);
            }
        }, "provider-self-test-probe");
        thread.setDaemon(true);
        thread.start();
        try {
            String host = "http://127.0.0.1:" + server.getLocalPort();
            ProviderProbe.probe("deepl", host + "/v2/translate", "key", "latency_optimized");
            ProviderProbe.probe("claude", host + "/v1/messages", "key", "claude-test");
        } finally {
            server.close();
            thread.join(5000);
        }
        if (serverFailure.get() != null) {
            throw new AssertionError("Local probe test server failed", serverFailure.get());
        }
        assertEquals(2, requests.size());
        assertEquals("DeepL-Auth-Key key", requests.get(0).headers.get("authorization"));
        assertTrue(requests.get(0).body.contains("text=ping"));
        assertEquals("key", requests.get(1).headers.get("x-api-key"));
        assertTrue(requests.get(1).body.contains("\"max_tokens\":1"));
    }

    /**
     * Every provider id the catalog advertises has to be constructible from the configuration, and
     * each of the four native ones must build its own protocol rather than the OpenAI-compatible
     * default. A missing credential is still reported as a missing credential, not as an unknown id.
     */
    private static void createsEveryNativeProviderFromTheConfiguration() throws Exception {
        Properties values = new Properties();
        OnlineProviderConfig.applyDefaults(values);
        for (String provider : new String[]{"deepl", "gemini", "claude", "azure-openai"}) {
            String message = "";
            try {
                OnlineProviderConfig.from(values).create(provider);
            } catch (Exception expected) {
                message = String.valueOf(expected.getMessage());
            }
            assertTrue(message.contains("is required"));
        }
        values.setProperty("deepl-api-key", "deepl-key");
        values.setProperty("gemini-api-key", "gemini-key");
        values.setProperty("claude-api-key", "claude-key");
        values.setProperty("azure-openai-api-key", "azure-key");
        values.setProperty("azure-openai-model", "deployment");
        OnlineProviderConfig configured = OnlineProviderConfig.from(values);
        assertTrue(configured.create("deepl").id().startsWith("deepl:api-free.deepl.com"));
        assertTrue(configured.create("gemini").id().startsWith("gemini:gemini-2.5-flash"));
        assertTrue(configured.create("claude").id().startsWith("claude:claude-sonnet-4-5"));
        assertTrue(configured.create("azure-openai").id().startsWith("azure-openai:deployment"));
        // A quality mode has to move the cache key of the two providers that take a system prompt,
        // and must leave DeepL's alone because DeepL has no prompt to change.
        Properties tuned = new Properties();
        tuned.putAll(values);
        OnlineProviderConfig.applyPromptSettings(tuned, TranslationQuality.HIGH, "");
        OnlineProviderConfig high = OnlineProviderConfig.from(tuned);
        assertTrue(high.create("gemini").id().contains("#"));
        assertTrue(high.create("claude").id().contains("#"));
        assertTrue(high.create("deepl").id().equals(configured.create("deepl").id()));
        // An unknown id is still refused rather than silently falling back to a default provider.
        assertThrows(() -> OnlineProviderConfig.from(values).create("not-a-provider"));
    }

    private static void assertTrue(boolean value) {
        if (!value) throw new AssertionError("Expected true");
    }

    private static void assertFalse(boolean value) {
        if (value) throw new AssertionError("Expected false");
    }

    private static void assertEquals(Object expected, Object actual) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void assertThrows(ThrowingRunnable runnable) {
        try {
            runnable.run();
        } catch (Exception expected) {
            return;
        }
        throw new AssertionError("Expected an exception");
    }

    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
