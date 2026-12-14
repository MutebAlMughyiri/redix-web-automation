// Copyright 2026 Tech Details. All rights reserved.
// Use of this file is governed by the LICENSE file at the root of this repository.

package redix.support;

import io.qameta.allure.AllureExternalKey;
import io.qameta.allure.AllureLifecycle;
import io.qameta.allure.AttachmentOptions;
import io.qameta.allure.FileSystemResultsWriter;
import io.qameta.allure.model.Label;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.StepResult;
import io.qameta.allure.model.TestResult;
import io.qameta.allure.util.ResultsUtils;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.jetbrains.annotations.NotNull;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.annotations.Test;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * What each case did, kept in Allure's open results format in the run's folder, reports/<its start> (redix-api #216): the case, named as its test
 * case is and carrying its test case UUID (testName), its groups, each step a named helper of Web took, each request that made its data, with the
 * JSON it sent and was answered, the page as the case ended, pass or fail, and how it ended. After the run, redix-api-automation's ReportPage draws
 * Extent's or Allure's page from it, as REDIX_REPORT says. Before the first case it waits for the web to answer, so a run never starts against
 * nothing.
 */
public final class Report implements ISuiteListener, ITestListener {
    private static final @NotNull Path RUN = Path.of("reports", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")));
    private static final @NotNull AllureLifecycle RECORD = new AllureLifecycle(new FileSystemResultsWriter(RUN.resolve("allure-results")));

    @Override
    public void onStart(final @NotNull ISuite suite) {
        waitForTheWeb();
    }

    @Override
    public void onFinish(final @NotNull ISuite suite) {
        Web.quit();
    }

    @Override
    public void onTestStart(final @NotNull ITestResult result) {
        final @NotNull AllureExternalKey key = AllureExternalKey.random(Report.class);
        final @NotNull Test test = result.getMethod().getConstructorOrMethod().getMethod().getAnnotation(Test.class);
        RECORD.scheduleTest(key, new TestResult().setName(nameOf(result)).setTestCaseId(test.testName()).setFullName(result.getMethod().getQualifiedName())
                .setLabels(labelsOf(result)));
        RECORD.startTest(key);
    }

    @Override
    public void onTestSuccess(final @NotNull ITestResult result) {
        end(result, Status.PASSED);
    }

    @Override
    public void onTestFailure(final @NotNull ITestResult result) {
        end(result, ResultsUtils.getStatus(result.getThrowable()).orElse(Status.BROKEN));
    }

    @Override
    public void onTestSkipped(final @NotNull ITestResult result) {
        if (RECORD.getCurrentRootKey().isEmpty()) {
            onTestStart(result);
        }
        end(result, Status.SKIPPED);
    }

    /** Adds a step called name, done, to the running case: Web's named helpers call it once they have done what the name says. */
    public static void step(final @NotNull String name) {
        if (RECORD.getCurrentRootKey().isPresent()) {
            RECORD.logStep(new StepResult().setName(name).setStatus(Status.PASSED));
        }
    }

    private static @NotNull String nameOf(final @NotNull ITestResult result) {
        final String description = result.getMethod().getDescription();
        return description == null || description.isBlank() ? result.getMethod().getMethodName() : description;
    }

    /** The class as the case's suite, and each of its groups as a tag: its use case, and a channel where it has one. */
    private static @NotNull List<Label> labelsOf(final @NotNull ITestResult result) {
        return new ArrayList<>(Stream.concat(Stream.of(ResultsUtils.createSuiteLabel(result.getTestClass().getRealClass().getSimpleName())),
                Arrays.stream(result.getMethod().getGroups()).map(ResultsUtils::createTagLabel)).toList());
    }

    /** Keeps the page as the case left it, when it is still open, ends the case with status, and closes the page. */
    private static void end(final @NotNull ITestResult result, final @NotNull Status status) {
        final @NotNull AllureExternalKey key = RECORD.getCurrentRootKey().orElseThrow();
        if (!Web.current().isClosed()) {
            RECORD.addAttachment("The page as the case ended", "image/png", new ByteArrayInputStream(Web.current().screenshot()), AttachmentOptions.withFileExtension(".png"));
        }
        RECORD.updateTest(key, test -> test.setStatus(status).setStatusDetails(ResultsUtils.getStatusDetails(result.getThrowable()).orElseGet(StatusDetails::new)));
        RECORD.stopTest(key);
        RECORD.writeTest(key);
        Web.close();
    }

    /** Waits up to a minute for the web's first page, as the server may still be bringing its database up to date. */
    private static void waitForTheWeb() {
        final @NotNull HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
        for (int tried = 0; tried < 60; tried++) {
            try {
                if (client.send(HttpRequest.newBuilder(URI.create(Web.URL + "/")).build(), HttpResponse.BodyHandlers.discarding()).statusCode() == 200) {
                    return;
                }
            } catch (final java.io.IOException notYet) {
                pause();
            } catch (final InterruptedException stopped) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        throw new IllegalStateException("The web at " + Web.URL + " did not answer for a minute: start the Dev server with its web first");
    }

    private static void pause() {
        try {
            Thread.sleep(Duration.ofSeconds(1));
        } catch (final InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Records each request that makes a case's data as a step of the running case, named by its method, path and status, with the JSON it sent and
     * was answered beside it, as the API suite's report does. A route under /auth/ keeps only its line: its bodies hold codes and tokens, and the
     * report is shared.
     */
    static final class Exchange implements Filter {
        @Override
        public @NotNull Response filter(final @NotNull FilterableRequestSpecification request, final @NotNull FilterableResponseSpecification response, final @NotNull FilterContext context) {
            final @NotNull Response answer = context.next(request, response);
            if (RECORD.getCurrentRootKey().isEmpty()) {
                return answer;
            }
            RECORD.startStep(new StepResult().setName(request.getMethod() + " " + request.getURI() + " → " + answer.getStatusCode()).setStatus(Status.PASSED));
            if (!request.getURI().contains("/auth/")) {
                final Object body = request.getBody();
                if (body != null) {
                    keep("sent", String.valueOf(body));
                }
                if (answer.getContentType().contains("json")) {
                    keep("answered", answer.asPrettyString());
                }
            }
            RECORD.stopStep();
            return answer;
        }

        private static void keep(final @NotNull String name, final @NotNull String json) {
            RECORD.addAttachment(name, "application/json", new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)), AttachmentOptions.withFileExtension(".json"));
        }
    }
}
