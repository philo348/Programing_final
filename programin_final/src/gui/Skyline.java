package gui;

import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;

// Small vector illustration for the sign-in panel.
final class Skyline extends Canvas {
    Skyline() {
        super(330, 275);
        var g = getGraphicsContext2D();
        g.setFill(Color.web("#174357"));
        g.fillOval(55, 46, 220, 220);
        g.setFill(Color.web("#4fbaa9"));
        g.fillRoundRect(41, 142, 248, 113, 6, 6);
        g.setFill(Color.web("#9bdfd0"));
        g.fillRoundRect(106, 82, 118, 173, 6, 6);
        g.setFill(Color.web("#d5f8ea"));
        g.fillRect(117, 83, 96, 172);
        g.setFill(Color.web("#087e78"));
        g.fillRect(160, 94, 10, 33);
        g.fillRect(149, 105, 32, 10);
        for (int i = 0; i < 8; i++)
            for (int j = 0; j < 3; j++) {
                int x = 52 + i * 30;
                g.setFill(Color.web(i < 2 || i > 5 ? "#18546a" : "#47968e"));
                g.fillRoundRect(x, 155 + 24 * j, 15, 13, 2, 2);
            }
        g.setFill(Color.web("#164455"));
        g.fillRect(145, 223, 40, 32);
        g.setFill(Color.web("#78d7c7"));
        g.fillRect(164, 223, 2, 32);
        g.fillRect(136, 218, 58, 6);
        g.setStroke(Color.web("#68b6b0"));
        g.setLineWidth(2);
        for (int x : new int[] {28, 302}) {
            g.setFill(Color.web("#258572"));
            g.fillOval(x - 15, 190, 30, 47);
            g.strokeLine(x, 212, x, 255);
        }
        g.strokeLine(7, 256, 323, 256);
        g.setStroke(Color.web("#6dabae"));
        g.strokeLine(42, 93, 82, 93);
        g.strokeLine(56, 99, 90, 99);
        g.strokeLine(247, 117, 304, 117);
        g.strokeLine(240, 123, 283, 123);
    }
}
