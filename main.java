import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Лабораторна робота №7. Багатопотокове програмування. Головне вікно з вибором завдання. */
public class Main7 {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Лабораторна робота №7");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new GridLayout(3, 1, 10, 10));
            ((JComponent) frame.getContentPane()).setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            JButton b1 = new JButton("Завдання 1 (варіант 10): юридичні та фізичні особи");
            JButton b2 = new JButton("Завдання 2 (варіант 2): бджоли та трутні");
            b1.addActionListener(e -> new Task1Frame().setVisible(true));
            b2.addActionListener(e -> new Task2Frame().setVisible(true));
            frame.add(new JLabel("Оберіть завдання", SwingConstants.CENTER));
            frame.add(b1);
            frame.add(b2);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}

// ЗАВДАННЯ 1 — ВАРІАНТ 10
class Person {
    final String kind;         
    final Color color;
    double x, y;               
    final double tx, ty;      
    boolean moving;            

    Person(String kind, Color color, double x, double y, double tx, double ty, boolean moving) {
        this.kind = kind;
        this.color = color;
        this.x = x;
        this.y = y;
        this.tx = tx;
        this.ty = ty;
        this.moving = moving;
    }
}

abstract class QuarterThread extends Thread {
    static final double V = 110;          
    static final int W = 640, H = 420;    

    private final List<Person> shared;    
    private final String kind;
    private volatile boolean running = true;

    QuarterThread(String name, String kind, List<Person> shared, int count, Color color) {
        super(name);
        setPriority(Thread.NORM_PRIORITY);
        this.kind = kind;
        this.shared = shared;
        Random rnd = new Random();
        Rectangle2D q = quarter();
        synchronized (shared) {
            for (int i = 0; i < count; i++) {
                double x = rnd.nextDouble() * W, y = rnd.nextDouble() * H;    
                double tx = q.getX() + rnd.nextDouble() * q.getWidth();        
                double ty = q.getY() + rnd.nextDouble() * q.getHeight();
                boolean moving = !q.contains(x, y);                            
                shared.add(new Person(kind, color, x, y, tx, ty, moving));
            }
        }
    }

    abstract Rectangle2D quarter();

    void stopWork() {
        running = false;
        interrupt();
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        while (running) {
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                return;
            }
            long now = System.nanoTime();
            double dt = (now - last) / 1e9;
            last = now;
            synchronized (shared) {
                for (Person p : shared) {
                    if (!p.kind.equals(kind) || !p.moving) continue;
                    double dx = p.tx - p.x, dy = p.ty - p.y;
                    double dist = Math.hypot(dx, dy), step = V * dt;
                    if (dist <= step) {          
                        p.x = p.tx;
                        p.y = p.ty;
                        p.moving = false;
                    } else {
                        p.x += dx / dist * step;
                        p.y += dy / dist * step;
                    }
                }
            }
        }
    }
}

class LegalEntityThread extends QuarterThread {
    static final String KIND = "Юридична особа";

    LegalEntityThread(List<Person> shared, int count) {
        super("Юридичні особи", KIND, shared, count, new Color(30, 90, 200));
    }

    @Override
    Rectangle2D quarter() { return new Rectangle2D.Double(0, 0, W / 2.0, H / 2.0); }
}

class IndividualThread extends QuarterThread {
    static final String KIND = "Фізична особа";

    IndividualThread(List<Person> shared, int count) {
        super("Фізичні особи", KIND, shared, count, new Color(30, 150, 60));
    }

    @Override
    Rectangle2D quarter() { return new Rectangle2D.Double(W / 2.0, H / 2.0, W / 2.0, H / 2.0); }
}

class Task1Frame extends JFrame {
    private List<Person> people;
    private QuarterThread[] threads;
    final JButton restart = new JButton("Запустити спочатку");

    private final JPanel canvas = new JPanel() {
        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = QuarterThread.W, h = QuarterThread.H;
            g.setColor(new Color(225, 235, 255));
            g.fillRect(0, 0, w / 2, h / 2);
            g.setColor(new Color(220, 245, 225));
            g.fillRect(w / 2, h / 2, w / 2, h / 2);
            g.setColor(Color.GRAY);
            g.drawString("Ціль юридичних осіб", 8, 16);
            g.drawString("Ціль фізичних осіб", w / 2 + 8, h - 8);
            synchronized (people) {                    
                for (Person p : people) {
                    int x = (int) Math.round(p.x), y = (int) Math.round(p.y);
                    g.setColor(p.color);
                    if (p.kind.equals(LegalEntityThread.KIND)) g.fillRect(x - 7, y - 7, 14, 14);
                    else g.fillOval(x - 7, y - 7, 14, 14);
                    g.setColor(p.moving ? Color.BLACK : Color.RED);  
                    if (p.kind.equals(LegalEntityThread.KIND)) g.drawRect(x - 7, y - 7, 14, 14);
                    else g.drawOval(x - 7, y - 7, 14, 14);
                }
            }
        }
    };

    Task1Frame() {
        super("Завдання 1 (варіант 10): юридичні та фізичні особи");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        canvas.setPreferredSize(new Dimension(QuarterThread.W, QuarterThread.H));
        canvas.setBackground(Color.WHITE);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(restart);
        top.add(new JLabel("  ■ юридична особа   ● фізична особа   червона рамка — нерухомий"));
        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);

        restart.addActionListener(e -> start());
        new javax.swing.Timer(30, e -> canvas.repaint()).start();
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) { stopThreads(); }
        });
        start();
        pack();
        setLocationRelativeTo(null);
    }

    private void stopThreads() {
        if (threads != null) for (QuarterThread t : threads) t.stopWork();
    }

    void start() {
        stopThreads();
        people = new ArrayList<>();
        threads = new QuarterThread[]{new LegalEntityThread(people, 8), new IndividualThread(people, 8)};
        for (QuarterThread t : threads) t.start();
    }
}

// ЗАВДАННЯ 2 — ВАРІАНТ 2

class Insect {
    final String kind;
    double x, y;                 
    final double homeX, homeY;   
    boolean toCorner = true;     
    double angle;                
    long nextTurn;              

    Insect(String kind, double x, double y) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.homeX = x;
        this.homeY = y;
    }

    void Show() {
        System.out.printf("%s: (%.1f; %.1f)%n", kind, x, y);
    }
}

abstract class BaseAI extends Thread {
    static final int W = 640, H = 420;

    protected final List<Insect> shared;   
    private final String kind;
    private final Object lock = new Object();
    private boolean paused = false;            
    private volatile boolean running = true;

    BaseAI(String name, String kind, List<Insect> shared) {
        super(name);
        setPriority(Thread.NORM_PRIORITY);   
        this.kind = kind;
        this.shared = shared;
    }

    protected abstract void move(Insect i, double dt);

    void pauseWork() {
        synchronized (lock) { paused = true; }
    }

    void resumeWork() {
        synchronized (lock) {
            paused = false;
            lock.notifyAll();
        }
    }

    boolean isPausedWork() {
        synchronized (lock) { return paused; }
    }

    void stopWork() {
        running = false;
        resumeWork();
        interrupt();
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        while (running) {
            try {
                synchronized (lock) {
                    while (paused && running) {
                        lock.wait();                    
                        last = System.nanoTime();       
                    }
                }
                Thread.sleep(25);
            } catch (InterruptedException e) {
                if (!running) return;
            }
            long now = System.nanoTime();
            double dt = Math.min((now - last) / 1e9, 0.2);
            last = now;
            synchronized (shared) {
                for (Insect i : shared) {
                    if (i.kind.equals(kind)) move(i, dt);
                }
            }
        }
    }
}

class WorkerBeeAI extends BaseAI {
    static final String KIND = "Бджола-робітник";
    static final double V = 100;

    WorkerBeeAI(List<Insect> shared) { super("Бджоли-робітники", KIND, shared); }

    @Override
    protected void move(Insect i, double dt) {
        double tx = i.toCorner ? 0 : i.homeX;
        double ty = i.toCorner ? 0 : i.homeY;
        double dx = tx - i.x, dy = ty - i.y, dist = Math.hypot(dx, dy), step = V * dt;
        if (dist <= step) {
            i.x = tx;
            i.y = ty;
            i.toCorner = !i.toCorner;      
        } else {
            i.x += dx / dist * step;
            i.y += dy / dist * step;
        }
    }
}

class DroneAI extends BaseAI {
    static final String KIND = "Трутень";
    static final double V = 70;
    static final double N = 1.5;       
    private final Random rnd = new Random();

    DroneAI(List<Insect> shared) { super("Трутні", KIND, shared); }

    @Override
    protected void move(Insect i, double dt) {
        long now = System.nanoTime();
        if (now >= i.nextTurn) {
            i.angle = rnd.nextDouble() * 2 * Math.PI;
            i.nextTurn = now + (long) (N * 1e9);
        }
        i.x += Math.cos(i.angle) * V * dt;
        i.y += Math.sin(i.angle) * V * dt;
        if (i.x < 0) { i.x = 0; i.angle = Math.PI - i.angle; }
        if (i.x > W) { i.x = W; i.angle = Math.PI - i.angle; }
        if (i.y < 0) { i.y = 0; i.angle = -i.angle; }
        if (i.y > H) { i.y = H; i.angle = -i.angle; }
    }
}

class Task2Frame extends JFrame {
    private static final String[] PRIORITY_NAMES = {"MIN_PRIORITY (1)", "NORM_PRIORITY (5)", "MAX_PRIORITY (10)"};
    private static final int[] PRIORITIES = {Thread.MIN_PRIORITY, Thread.NORM_PRIORITY, Thread.MAX_PRIORITY};

    private final List<Insect> insects = new ArrayList<>();
    final BaseAI[] ais;
    final JButton[] pauseButtons = new JButton[2];
    final JButton[] resumeButtons = new JButton[2];
    @SuppressWarnings("unchecked")
    final JComboBox<String>[] priorityBoxes = (JComboBox<String>[]) new JComboBox[2];
    private final JLabel[] stateLabels = new JLabel[2];

    private final JPanel canvas = new JPanel() {
        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(120, 70, 20));
            g.fillOval(-18, -18, 36, 36);                      
            g.setColor(Color.GRAY);
            g.drawString("вулик", 22, 14);
            synchronized (insects) {                            
                for (Insect i : insects) {
                    int x = (int) Math.round(i.x), y = (int) Math.round(i.y);
                    if (i.kind.equals(WorkerBeeAI.KIND)) {
                        g.setColor(new Color(255, 205, 0));
                        g.fillOval(x - 6, y - 6, 12, 12);
                        g.setColor(Color.BLACK);
                        g.drawOval(x - 6, y - 6, 12, 12);
                        g.drawLine(x - 2, y - 6, x - 2, y + 6);
                        g.drawLine(x + 2, y - 6, x + 2, y + 6);
                    } else {
                        g.setColor(new Color(150, 90, 50));
                        g.fillOval(x - 9, y - 9, 18, 18);
                        g.setColor(Color.BLACK);
                        g.drawOval(x - 9, y - 9, 18, 18);
                    }
                }
            }
        }
    };

    Task2Frame() {
        super("Завдання 2 (варіант 2): бджоли та трутні");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        Random rnd = new Random();
        for (int k = 0; k < 6; k++) {
            insects.add(new Insect(WorkerBeeAI.KIND, 150 + rnd.nextInt(480), 120 + rnd.nextInt(290)));
            insects.add(new Insect(DroneAI.KIND, rnd.nextInt(BaseAI.W), rnd.nextInt(BaseAI.H)));
        }
        ais = new BaseAI[]{new WorkerBeeAI(insects), new DroneAI(insects)};
        String[] titles = {"Бджоли-робітники", "Трутні"};

        canvas.setPreferredSize(new Dimension(BaseAI.W, BaseAI.H));
        canvas.setBackground(new Color(250, 255, 235));

        JPanel control = new JPanel(new GridLayout(2, 1, 0, 4));
        for (int n = 0; n < 2; n++) {
            final int idx = n;
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
            pauseButtons[n] = new JButton("Пауза");
            resumeButtons[n] = new JButton("Продовжити");
            resumeButtons[n].setEnabled(false);
            priorityBoxes[n] = new JComboBox<>(PRIORITY_NAMES);
            priorityBoxes[n].setSelectedIndex(1);
            stateLabels[n] = new JLabel();

            pauseButtons[n].addActionListener(e -> {
                ais[idx].pauseWork();
                pauseButtons[idx].setEnabled(false);
                resumeButtons[idx].setEnabled(true);
            });
            resumeButtons[n].addActionListener(e -> {
                ais[idx].resumeWork();
                pauseButtons[idx].setEnabled(true);
                resumeButtons[idx].setEnabled(false);
            });
            priorityBoxes[n].addActionListener(e ->
                    ais[idx].setPriority(PRIORITIES[priorityBoxes[idx].getSelectedIndex()]));

            JLabel title = new JLabel(titles[n]);
            title.setPreferredSize(new Dimension(130, 20));
            row.add(title);
            row.add(pauseButtons[n]);
            row.add(resumeButtons[n]);
            row.add(new JLabel("Пріоритет:"));
            row.add(priorityBoxes[n]);
            stateLabels[n].setBorder(BorderFactory.createEmptyBorder(0, 140, 2, 0));
            JPanel block = new JPanel(new BorderLayout());
            block.add(row, BorderLayout.CENTER);
            block.add(stateLabels[n], BorderLayout.SOUTH);
            control.add(block);
        }

        setLayout(new BorderLayout());
        add(canvas, BorderLayout.CENTER);
        add(control, BorderLayout.SOUTH);

        new javax.swing.Timer(30, e -> {
            canvas.repaint();
            for (int n = 0; n < 2; n++) {
                stateLabels[n].setText("стан: " + ais[n].getState() + ", пріоритет " + ais[n].getPriority());
            }
        }).start();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) { for (BaseAI a : ais) a.stopWork(); }
        });
        for (BaseAI a : ais) a.start();
        pack();
        setLocationRelativeTo(null);
    }
}
