package dev.claudeclient.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class PadTest {
    /** A hat, two buttons, the wheel and two pedals that rest at 1, as a Logitech G29 reports them. */
    private final Pad wheel = new Pad("G29", new int[]{Pad.HAT, Pad.BUTTON, Pad.BUTTON, Pad.AXIS, Pad.AXIS, Pad.AXIS});

    private int bind(float... pressed) {
        wheel.update(new float[]{0, 0, 0, 0.0086f, 1, 1});
        wheel.listen();
        assertEquals(0, wheel.changed());
        wheel.update(pressed);
        return wheel.changed();
    }

    @Test
    public void bindsAPedalAndPressesItFromAQuarterOfItsWay() {
        int code = bind(0, 0, 0, 0.0086f, 1, 0.4f);
        assertEquals("Pedal 3", Pad.name(code));
        assertTrue(Pad.isCode(code));
        assertEquals(wheel.id, Pad.idIn(code));
        assertTrue(wheel.isDown(code, false));
        wheel.update(new float[]{0, 0, 0, 0, 1, 0.55f});
        assertFalse(wheel.isDown(code, false));
        assertTrue(wheel.isDown(code, true));
        wheel.update(new float[]{0, 0, 0, 0, -1, 1});
        assertFalse(wheel.isDown(code, true));
    }

    @Test
    public void aPedalThatReportsNothingYetIsNotDown() {
        int code = bind(0, 0, 0, 0, -1, 1);
        Pad restarted = new Pad("G29", new int[]{Pad.HAT, Pad.BUTTON, Pad.BUTTON, Pad.AXIS, Pad.AXIS, Pad.AXIS});
        restarted.update(new float[6]);
        assertFalse(restarted.isDown(code, false));
        restarted.listen();
        // It moves for the first time: from 1, not from 0.
        restarted.update(new float[]{0, 0, 0, 0, 0.95f, 0});
        assertEquals(0, restarted.changed());
        assertFalse(restarted.isDown(code, false));
        restarted.update(new float[]{0, 0, 0, 0, -0.9f, 0});
        assertEquals(code, restarted.changed());
        assertTrue(restarted.isDown(code, false));
    }

    @Test
    public void bindsButtonsHatsAndSticks() {
        int button = bind(0, 0, 1, 0, 1, 1), hat = bind(0.25f, 0, 0, 0, 1, 1), left = bind(0, 0, 0, -0.7f, 1, 1), right = bind(0, 0, 0, 0.7f, 1, 1);
        assertEquals("Button 2", Pad.name(button));
        assertEquals("Hat up", Pad.name(hat));
        assertEquals("Axis 1 -", Pad.name(left));
        assertEquals("Axis 1 +", Pad.name(right));
        assertFalse(wheel.isDown(button, false));
        assertFalse(wheel.isDown(left, false));
        assertTrue(wheel.isDown(right, false));
        assertNotEquals(Pad.idOf("G29"), Pad.idOf("G920"));
    }

    @Test
    public void aButtonThatIsStillHeldDoesNotCount() {
        wheel.update(new float[]{0, 1, 0, 0, 1, 1});
        wheel.listen();
        assertEquals(0, wheel.changed());
        wheel.update(new float[]{0, 0, 0, 0, 1, 1});
        assertEquals(0, wheel.changed());
        wheel.update(new float[]{0, 1, 0, 0, 1, 1});
        assertEquals("Button 1", Pad.name(wheel.changed()));
    }
}
