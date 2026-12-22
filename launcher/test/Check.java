package hub.deck;

/** Run by build.ps1 on the computer: stops the build if the night hours or the brightness slider are wrong. */
public class Check {
    static void ok(boolean b, String what) { if (!b) throw new AssertionError(what); }
    public static void main(String[] a) {
        ok(App.nightAt(22, 22, 7) && App.nightAt(0, 22, 7) && App.nightAt(6, 22, 7), "22-7 is night");
        ok(!App.nightAt(7, 22, 7) && !App.nightAt(21, 22, 7), "22-7 is day");
        ok(App.nightAt(1, 1, 5) && !App.nightAt(5, 1, 5) && !App.nightAt(0, 1, 5), "1-5");
        ok(!App.nightAt(3, 3, 3), "same hour means no night");
        for (int high : new int[]{255, 4095}) {
            ok(App.value(0, 2, high) == 2 && App.value(1, 2, high) == high, "slider ends");
            for (int v = 2; v <= high; v++) ok(Math.abs(App.value(App.slider(v, 2, high), 2, high) - v) <= 1, "slider at " + v + " of " + high);
        }
        System.out.println("Checks passed");
    }
}
