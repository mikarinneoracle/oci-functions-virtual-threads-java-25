package com.example.fn;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fnproject.fn.testing.FnResult;
import com.fnproject.fn.testing.FnTestingRule;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

public class HelloFunctionTest {

    @Rule
    public final FnTestingRule testing = FnTestingRule.createDefault();

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    public void shouldRunSequentialWhenVtIsZero() throws Exception {
        testing.givenEvent().withBody("{\"vt\":0,\"count\":3}").enqueue();
        testing.thenRun(HelloFunction.class, "handleRequest");

        FnResult result = testing.getOnlyResult();
        HelloFunction.Result output = mapper.readValue(result.getBodyAsString(), HelloFunction.Result.class);
        
        assertEquals("sequential", output.mode);
        assertEquals(3, output.count);
        assertTrue("Sequential should take ~3 seconds", output.durationMs >= 2900 && output.durationMs < 4000);
        assertNotNull(output.message);
    }

    @Test
    public void shouldRunParallelWhenVtIsOne() throws Exception {
        testing.givenEvent().withBody("{\"vt\":1,\"count\":5}").enqueue();
        testing.thenRun(HelloFunction.class, "handleRequest");

        FnResult result = testing.getOnlyResult();
        HelloFunction.Result output = mapper.readValue(result.getBodyAsString(), HelloFunction.Result.class);
        
        assertEquals("parallel", output.mode);
        assertEquals(5, output.count);
        assertTrue("Parallel should take ~1 second (not 5)", output.durationMs >= 900 && output.durationMs < 2000);
        assertNotNull(output.message);
    }

    @Test
    public void shouldUseDefaultsWhenNoInput() throws Exception {
        testing.givenEvent().withBody("{}").enqueue();
        testing.thenRun(HelloFunction.class, "handleRequest");

        FnResult result = testing.getOnlyResult();
        HelloFunction.Result output = mapper.readValue(result.getBodyAsString(), HelloFunction.Result.class);
        
        assertEquals("sequential", output.mode); // vt defaults to 0
        assertEquals(5, output.count); // count defaults to 5
        assertTrue("Default sequential should take ~5 seconds", output.durationMs >= 4900 && output.durationMs < 6000);
    }
}
