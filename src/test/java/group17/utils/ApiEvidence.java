package group17.utils;

import io.qameta.allure.Allure;
import io.restassured.filter.Filter;
import java.net.URI;

public final class ApiEvidence {
    private ApiEvidence() {}

    public static Filter redacted() {
        return (request, response, chain) -> {
            var actual = chain.next(request, response);
            Allure.addAttachment("HTTP exchange", "text/plain",
                    request.getMethod() + " " + URI.create(request.getURI()).getPath()
                            + "\nHTTP " + actual.statusCode());
            return actual;
        };
    }
}
