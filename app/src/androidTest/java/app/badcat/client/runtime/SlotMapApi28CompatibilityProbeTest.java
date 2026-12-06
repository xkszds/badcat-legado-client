package app.badcat.client.runtime;

import static org.junit.Assert.assertEquals;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.htmlunit.corejs.javascript.Context;
import org.htmlunit.corejs.javascript.SlotMapApi28CompatibilityProbe;
import org.htmlunit.corejs.javascript.TopLevel;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class SlotMapApi28CompatibilityProbeTest {
    @Test
    public void standardRhinoScopeExecutesOnDevice() {
        Context cx = Context.enter();
        try {
            TopLevel scope = cx.initStandardObjects();
            Object result = cx.evaluateString(scope, "var n = 40; n + 2;", "api28-slotmap", 1, null);
            assertEquals(42.0, Context.toNumber(result), 0.0);
        } finally {
            Context.exit();
        }
    }

    @Test
    public void propertyPromotionPreservesValuesAndVisibility() {
        SlotMapApi28CompatibilityProbe.verifyPropertyPromotionAndVisibility();
    }

    @Test
    public void compareExchangePreservesWitnessAndMismatch() {
        SlotMapApi28CompatibilityProbe.verifyWitnessAndMismatch();
    }

    @Test
    public void contendedPromotionHasSingleWinnerAndPublishesWinner() throws Exception {
        SlotMapApi28CompatibilityProbe.verifyContendedPromotion();
    }
}
