package io.github.zoonone.toolshop.base;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/** 테스트가 실패했을 때만 trace를 파일로 저장하도록 UiTestBase에 알려준다. */
public class TraceOnFailure implements AfterTestExecutionCallback {

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getRequiredTestInstance() instanceof UiTestBase test) {
            String name = context.getRequiredTestClass().getSimpleName() + "-" + context.getRequiredTestMethod().getName();
            test.finishTrace(context.getExecutionException().isPresent(), name);
        }
    }
}
