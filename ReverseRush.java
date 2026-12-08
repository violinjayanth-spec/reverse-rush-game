import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class ReverseRush extends JPanel implements ActionListener, KeyListener {
    private static final int WIDTH = 560;
    private static final int HEIGHT = 760;
    private static final int LANE_COUNT = 3;
    private static final int COINS_FOR_POWER = 10;
    private static final long POWER_DURATION_MS = 10_000;
    private static final long JUMP_DURATION_MS = 700;

    private enum ItemType {
        COIN, TRAFFIC, OBSTACLE
    }

    private static class RoadItem {
        ItemType type;
        int lane;
        double y;
        int size;

        RoadItem(ItemType type, int lane, double y, int size) {
            this.type = type;
            this.lane = lane;
            this.y = y;
            this.size = size;
        }
    }

    private final Timer timer = new Timer(16, this);
    private final ArrayList<RoadItem> items = new ArrayList<RoadItem>();
    private final Random random = new Random();
    private final boolean[] keys = new boolean[256];

    private double playerX;
    private double roadOffset;
    private double spawnTimer;
    private int coins;
    private int coinsTowardPower;
    private int score;
    private int bestScore;
    private int coinsCollected;
    private boolean gameOver;
    private boolean paused;
    private long jumpEndTime;
    private long powerEndTime;
    private long lastFrameTime;

    public ReverseRush() {
        setPreferredSize(new java.awt.Dimension(WIDTH, HEIGHT));
        setFocusable(true);
        addKeyListener(this);
        resetGame();
        timer.start();
    }

    private void resetGame() {
        items.clear();
        coins = 0;
        coinsTowardPower = 0;
        score = 0;
        coinsCollected = 0;
        spawnTimer = 0;
        roadOffset = 0;
        playerX = WIDTH / 2.0;
        jumpEndTime = 0;
        powerEndTime = 0;
        gameOver = false;
        paused = false;
        lastFrameTime = System.currentTimeMillis();
    }

    private int laneCenter(int lane) {
        int roadLeft = 70;
        int roadWidth = WIDTH - 140;
        return roadLeft + roadWidth * lane / LANE_COUNT + roadWidth / (LANE_COUNT * 2);
    }

    private double scrollSpeed() {
        return 250 + Math.min(score * 0.18, 170);
    }

    private boolean isJumping(long now) {
        return now < jumpEndTime;
    }

    private boolean isPowered(long now) {
        return now < powerEndTime;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        long now = System.currentTimeMillis();
        double delta = Math.min((now - lastFrameTime) / 1000.0, 0.05);
        lastFrameTime = now;

        if (!gameOver && !paused) {
            updateGame(delta, now);
        }
        repaint();
    }

    private void updateGame(double delta, long now) {
        double moveSpeed = 360 * delta;
        if (keys[KeyEvent.VK_LEFT] || keys[KeyEvent.VK_A]) {
            playerX -= moveSpeed;
        }
        if (keys[KeyEvent.VK_RIGHT] || keys[KeyEvent.VK_D]) {
            playerX += moveSpeed;
        }

        int leftEdge = 86;
        int rightEdge = WIDTH - 86;
        playerX = Math.max(leftEdge, Math.min(rightEdge, playerX));

        double speed = scrollSpeed();
        roadOffset = (roadOffset + speed * delta) % 80;
        score += (int) (speed * delta / 12);

        spawnTimer -= delta;
        if (spawnTimer <= 0) {
            spawnItems();
            spawnTimer = Math.max(0.42, 0.78 - score / 8000.0) + random.nextDouble() * 0.3;
        }

        int playerY = HEIGHT - 145;
        boolean jumping = isJumping(now);
        boolean powered = isPowered(now);
        Iterator<RoadItem> iterator = items.iterator();
        while (iterator.hasNext()) {
            RoadItem item = iterator.next();
            item.y += speed * delta;

            if (item.type == ItemType.COIN && collidesWithCoin(item, playerY)) {
                iterator.remove();
                coins++;
                coinsCollected++;
                coinsTowardPower++;
                score += 25;
                if (coinsTowardPower >= COINS_FOR_POWER) {
                    coinsTowardPower -= COINS_FOR_POWER;
                    powerEndTime = now + POWER_DURATION_MS;
                }
                continue;
            }

            if (item.type != ItemType.COIN && collidesWithCar(item, playerY)) {
                if (item.type == ItemType.TRAFFIC && powered) {
                    iterator.remove();
                    score += 100;
                    continue;
                }
                if (!jumping) {
                    gameOver = true;
                    bestScore = Math.max(bestScore, score);
                    break;
                }
            }

            if (item.y > HEIGHT + 80) {
                iterator.remove();
            }
        }
    }

    private void spawnItems() {
        int lane = random.nextInt(LANE_COUNT);
        double y = -55;
        int roll = random.nextInt(100);

        if (roll < 42) {
            for (int i = 0; i < 4; i++) {
                items.add(new RoadItem(ItemType.COIN, lane, y - i * 48, 22));
            }
        } else if (roll < 72) {
            items.add(new RoadItem(ItemType.TRAFFIC, lane, y, 48));
        } else {
            items.add(new RoadItem(ItemType.OBSTACLE, lane, y, 42));
        }
    }

    private boolean collidesWithCoin(RoadItem item, int playerY) {
        int x = laneCenter(item.lane);
        return Math.abs(x - playerX) < 34 && Math.abs(item.y - (playerY + 36)) < 46;
    }

    private boolean collidesWithCar(RoadItem item, int playerY) {
        int x = laneCenter(item.lane);
        return Math.abs(x - playerX) < (item.type == ItemType.TRAFFIC ? 42 : 38)
                && Math.abs(item.y - (playerY + 36)) < 55;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawRoad(g);
        for (RoadItem item : items) {
            drawItem(g, item);
        }
        drawPlayer(g, System.currentTimeMillis());
        drawHud(g);

        if (paused) {
            drawOverlay(g, "PAUSED", "Press P to keep racing");
        } else if (gameOver) {
            drawOverlay(g, "CRASH!", "Press R to race again");
        }
        g.dispose();
    }

    private void drawRoad(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(31, 124, 81), 0, HEIGHT, new Color(16, 79, 58)));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(new Color(38, 42, 48));
        g.fillRoundRect(58, -20, WIDTH - 116, HEIGHT + 40, 24, 24);
        g.setColor(new Color(245, 204, 74));
        g.setStroke(new BasicStroke(4));
        g.drawLine(70, 0, 70, HEIGHT);
        g.drawLine(WIDTH - 70, 0, WIDTH - 70, HEIGHT);

        g.setColor(new Color(219, 224, 222, 150));
        for (int lane = 1; lane < LANE_COUNT; lane++) {
            int x = 70 + (WIDTH - 140) * lane / LANE_COUNT;
            for (int y = -80 + (int) roadOffset; y < HEIGHT; y += 80) {
                g.fillRoundRect(x - 2, y, 4, 42, 4, 4);
            }
        }

        g.setColor(new Color(255, 255, 255, 30));
        for (int y = -100 + (int) (roadOffset * 1.4); y < HEIGHT; y += 130) {
            g.fillOval(20, y, 26, 42);
            g.fillOval(WIDTH - 46, y + 38, 26, 42);
        }
    }

    private void drawItem(Graphics2D g, RoadItem item) {
        int x = laneCenter(item.lane);
        int y = (int) item.y;
        if (item.type == ItemType.COIN) {
            g.setColor(new Color(111, 72, 10, 110));
            g.fillOval(x - 12, y - 10, 26, 26);
            g.setPaint(new GradientPaint(x - 9, y - 12, new Color(255, 245, 136),
                    x + 10, y + 12, new Color(226, 146, 12)));
            g.fillOval(x - 11, y - 13, 22, 26);
            g.setColor(new Color(255, 250, 203));
            g.setStroke(new BasicStroke(2));
            g.drawOval(x - 6, y - 8, 12, 16);
        } else if (item.type == ItemType.TRAFFIC) {
            drawCar(g, x, y, new Color(73, 157, 231), false, false);
        } else {
            g.setColor(new Color(12, 20, 17, 100));
            g.fillRoundRect(x - 22, y + 8, 44, 16, 7, 7);
            g.setColor(new Color(236, 89, 49));
            g.fillRoundRect(x - 21, y - 15, 42, 38, 8, 8);
            g.setColor(new Color(255, 221, 130));
            g.fillRect(x - 15, y - 5, 30, 7);
            g.setColor(new Color(67, 47, 42));
            g.fillRoundRect(x - 25, y - 9, 7, 18, 3, 3);
            g.fillRoundRect(x + 18, y - 9, 7, 18, 3, 3);
        }
    }

    private void drawPlayer(Graphics2D g, long now) {
        boolean jumping = isJumping(now);
        boolean powered = isPowered(now);
        int y = HEIGHT - 145;
        if (jumping) {
            g.setColor(new Color(0, 0, 0, 70));
            g.fillOval((int) playerX - 27, y + 45, 54, 22);
            y -= 42;
        }
        if (powered) {
            g.setColor(new Color(255, 104, 20, 190));
            int flicker = (int) (System.currentTimeMillis() / 70 % 8);
            g.fillOval((int) playerX - 23 - flicker, y + 52, 16, 32 + flicker);
            g.fillOval((int) playerX + 8, y + 49, 16 + flicker, 36);
            g.setColor(new Color(255, 218, 74, 200));
            g.fillOval((int) playerX - 12, y + 57, 24, 26);
        }
        drawCar(g, (int) playerX, y, powered ? new Color(227, 67, 34) : new Color(236, 190, 48),
                true, jumping);
    }

    private void drawCar(Graphics2D g, int x, int y, Color body, boolean player, boolean airborne) {
        g.setColor(new Color(0, 0, 0, airborne ? 40 : 90));
        g.fillOval(x - 25, y + 55, 50, 20);
        g.setColor(new Color(24, 27, 30));
        g.fillRoundRect(x - 27, y + 10, 9, 23, 4, 4);
        g.fillRoundRect(x + 18, y + 10, 9, 23, 4, 4);
        g.fillRoundRect(x - 27, y + 42, 9, 23, 4, 4);
        g.fillRoundRect(x + 18, y + 42, 9, 23, 4, 4);
        g.setPaint(new GradientPaint(x - 23, y, body.brighter(), x + 23, y + 60, body.darker()));
        g.fillRoundRect(x - 22, y, 44, 68, 13, 13);
        g.setColor(new Color(40, 54, 65));
        g.fillRoundRect(x - 16, y + 17, 32, 18, 7, 7);
        g.setColor(new Color(156, 207, 220));
        g.fillRoundRect(x - 13, y + 19, 26, 13, 5, 5);
        g.setColor(new Color(255, 246, 182));
        g.fillRoundRect(x - 16, y + 3, 9, 5, 3, 3);
        g.fillRoundRect(x + 7, y + 3, 9, 5, 3, 3);
        g.setColor(new Color(250, 93, 73));
        g.fillRoundRect(x - 16, y + 60, 9, 5, 3, 3);
        g.fillRoundRect(x + 7, y + 60, 9, 5, 3, 3);
        if (player) {
            g.setColor(new Color(255, 255, 255, 170));
            g.setFont(new Font("SansSerif", Font.BOLD, 9));
            g.drawString("R", x - 3, y + 48);
        }
    }

    private void drawHud(Graphics2D g) {
        g.setColor(new Color(10, 17, 24, 205));
        g.fillRoundRect(16, 14, WIDTH - 32, 76, 18, 18);

        g.setFont(new Font("SansSerif", Font.BOLD, 17));
        g.setColor(Color.WHITE);
        g.drawString("REVERSE RUSH", 30, 40);
        g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        g.setColor(new Color(206, 218, 226));
        g.drawString("SCORE  " + score, 30, 67);
        g.drawString("COINS  " + coins, 162, 67);
        g.drawString("BEST  " + Math.max(bestScore, score), 270, 67);

        int barX = WIDTH - 145;
        int barY = 27;
        g.setFont(new Font("SansSerif", Font.BOLD, 11));
        long now = System.currentTimeMillis();
        if (isPowered(now)) {
            double progress = (double) (powerEndTime - now) / POWER_DURATION_MS;
            g.setColor(new Color(255, 135, 38));
            g.drawString("FIRE " + String.format("%.1f", (powerEndTime - now) / 1000.0) + "s", barX, barY);
            g.setColor(new Color(72, 72, 78));
            g.fillRoundRect(barX, barY + 8, 112, 9, 8, 8);
            g.setColor(new Color(255, 128, 27));
            g.fillRoundRect(barX, barY + 8, (int) (112 * progress), 9, 8, 8);
        } else {
            g.setColor(new Color(225, 190, 76));
            g.drawString("FIRE " + coinsTowardPower + "/" + COINS_FOR_POWER, barX, barY);
            g.setColor(new Color(72, 72, 78));
            g.fillRoundRect(barX, barY + 8, 112, 9, 8, 8);
            g.setColor(new Color(245, 190, 44));
            g.fillRoundRect(barX, barY + 8, 112 * coinsTowardPower / COINS_FOR_POWER, 9, 8, 8);
        }

        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g.setColor(new Color(255, 255, 255, 210));
        g.drawString("← → / A D  steer     SPACE  jump     P  pause", 75, HEIGHT - 21);
    }

    private void drawOverlay(Graphics2D g, String title, String subtitle) {
        g.setColor(new Color(3, 8, 12, 175));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        g.setColor(new Color(17, 27, 36, 235));
        g.fillRoundRect(63, 270, WIDTH - 126, 190, 24, 24);
        g.setColor(title.equals("CRASH!") ? new Color(255, 105, 78) : new Color(255, 207, 73));
        g.setFont(new Font("SansSerif", Font.BOLD, 42));
        drawCentered(g, title, 345);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 17));
        drawCentered(g, subtitle, 390);
        if (gameOver) {
            g.setColor(new Color(202, 215, 224));
            g.setFont(new Font("SansSerif", Font.PLAIN, 14));
            drawCentered(g, "Final score: " + score + "     Coins: " + coinsCollected, 425);
        }
    }

    private void drawCentered(Graphics2D g, String text, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (WIDTH - metrics.stringWidth(text)) / 2, y);
    }

    @Override
    public void keyPressed(KeyEvent event) {
        int code = event.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = true;
        }
        if (code == KeyEvent.VK_SPACE && !gameOver && !paused
                && !isJumping(System.currentTimeMillis())) {
            jumpEndTime = System.currentTimeMillis() + JUMP_DURATION_MS;
        } else if (code == KeyEvent.VK_P && !gameOver) {
            paused = !paused;
            lastFrameTime = System.currentTimeMillis();
        } else if (code == KeyEvent.VK_R && gameOver) {
            resetGame();
        }
    }

    @Override
    public void keyReleased(KeyEvent event) {
        int code = event.getKeyCode();
        if (code >= 0 && code < keys.length) {
            keys[code] = false;
        }
    }

    @Override
    public void keyTyped(KeyEvent event) {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                JFrame frame = new JFrame("Reverse Rush");
                ReverseRush game = new ReverseRush();
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.setResizable(false);
                frame.add(game);
                frame.pack();
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);
                game.requestFocusInWindow();
            }
        });
    }
}
