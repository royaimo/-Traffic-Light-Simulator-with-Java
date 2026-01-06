package traffic;

import java.io.IOException;
import java.util.Scanner;

public class Main {
    public static final Scanner scanner = new Scanner(System.in);
    private static int number = 0;
    private static int roads = 0;
    public static int intervals = 0;

    public volatile static int timer = 0;
    public volatile static int countdownTimer = 0;
    static Thread timerThread;
    static volatile boolean exitSystemState;
    public static volatile boolean isOpened = false;
    private static boolean running = true; // nuevo campo para controlar el menú
    static CircularQueue queue;//queue para agregar roads

    public static void main(String[] args) {
        menu();
    }

    private static void menu() {

        System.out.println("Welcome to the traffic management system!");

        System.out.println("Input the number of roads:");
        roads = checkNumber();
        queue = new CircularQueue(roads);//los caminos indican el 'size' del array cola

        System.out.println("Input the interval:");
        intervals = checkNumber();
        countdownTimer = intervals;

        // arrancamos el hilo timer
        timerThread = new Thread(new MiRunnable());
        timerThread.setName("QueueThread");
        timerThread.setDaemon(true); // no bloquea la JVM si main termina
        timerThread.start();

        menuState();

    }

    private static void menuState() {
        while (running) {
            System.out.print("""
                    Menu:
                    1. Add road
                    2. Delete road
                    3. Open system
                    0. Quit
                    """);
            // Usamos nextLine para evitar problemas con el newline remanente
            String line;
            synchronized (scanner) {
                line = scanner.nextLine();
            }
            if (line.isEmpty()) {
                // si el usuario presiona solo Enter, volvemos a mostrar el menu
                continue;
            }
            int option; //option no debe inicializarse para que entre al try con el input
            //del usuario, si la option es incorrecta, el catch analiza option, imprime "incorrect.."
            //espera al usuario que de Enter y continue le dice volve al while de inicio
            try {
                option = Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("incorrect option");
                synchronized (scanner) {
                    scanner.nextLine();
                }
                continue;
            }

            switch (option) {
                case 1 -> addRoads();
                case 2 -> deleteRoads();
                case 3 -> openSystemState();
                case 0 -> {
                    System.out.println("Bye!");
                    running = false;
                }
                default -> {
                    System.out.println("incorrect option");
                    synchronized (scanner) {
                        scanner.nextLine();//espera un enter para seguir mostrando el menu
                    }
                }
            }
        }
    }

    private static int checkNumber() {
        String input;
        while (true) {
            synchronized (scanner) {
                input = scanner.nextLine().trim();
            }
            try {
                if (Integer.parseInt(input) <= 0) {
                    System.out.println("Error! Incorrect Input. Try again:");
                } else {
                    number = Integer.parseInt(input);
                    return number;
                }
            } catch (Exception e) {
                System.out.println("Error! Incorrect Input. Try again:");
            }
        }
    }

    static class MiRunnable implements Runnable {
        @Override
        public void run() {
            while (true) {
                try {
                    Thread.sleep(1000);
                    timer++;

                    if (!queue.isEmpty() && isOpened){
                        countdownTimer --;

                        if (countdownTimer == 0) {
                            String road = queue.dequeue();
                            queue.enqueue(road);
                            countdownTimer = intervals;
                        }
                    }
                    
                } catch (InterruptedException e) {
                    e.printStackTrace();
                    break;
                }
            }
        }
    }

    static void openSystemState() {
        exitSystemState = false;

        // HILO QUE ESCUCHA ENTER
        Thread inputWatcher = new Thread(() -> {
            // nota: usamos nextLine para esperar Enter; si hay un newline remanente, ya lo consumimos en menuState
            synchronized (scanner) {
                scanner.nextLine();// se desbloquea cuando el usuario toca Enter
            }
            exitSystemState = true;// avisamos que hay que salir
            isOpened = false;
        }, "InputWatcher");

        inputWatcher.setDaemon(true);
        inputWatcher.start();//inicia hilo veedor de salida


        // LOOP QUE MUESTRA EL ESTADO CADA 1s
        while (!exitSystemState) {
            isOpened  = true;
            //System.out.printf("! %ds. have passed since system startup !\n", timer);
            System.out.printf("! Number of roads: %d !\n", roads);
            System.out.printf("! Interval: %d !\n\n", intervals);
            queue.printQueue(); // imprime SOLO si hay roads
            System.out.println("! Press \"Enter\" to open menu !");

            try {
                Thread.sleep(1000); //imprime cada 1 segundo el System state
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    static void addRoads() {
        System.out.println("Input road name:");
        String roadName;
        synchronized (scanner) {
            roadName = scanner.nextLine();
        }
        synchronized (queue) {
            queue.enqueue(roadName);
        }
    }

    static void deleteRoads() {
        queue.dequeue();

    }

    static void clearConsole() {
        try {
            var clearCommand = System.getProperty("os.name").contains("Windows")
                    ? new ProcessBuilder("cmd", "/c", "cls")
                    : new ProcessBuilder("clear");
            clearCommand.inheritIO().start().waitFor();
        } catch (IOException | InterruptedException e) {
        }
    }
}//ending class Main


class CircularQueue {
    String[] theQueue;
    int size, front, rear;

    public CircularQueue(int numberOfRoads) {
        this.size = numberOfRoads;
        theQueue = new String[size];
        front = rear = -1;
    }

    boolean isFull() {
        return (rear + 1) % size == front;
    }

    boolean isEmpty() {
        return front == -1;
    }

    void enqueue(String valueToEnqueue) {

        if (isFull()) {
            System.out.println("Queue is full");
            return;
        }

        if (isEmpty()) {
            front = rear = 0;
        } else {
            rear = (rear + 1) % size;
        }

        theQueue[rear] = valueToEnqueue;
        //System.out.println(valueToEnqueue + " Added!\n");
    }

    String dequeue() {
        if (isEmpty()) {
            System.out.println("Queue is empty");
            return null;
        }

        String valueToDelete = theQueue[front];

        if (rear == front) { //si queda un elemento
            front = rear = -1; // front y rear quedan en primera posicion
        } else {
            front = (front + 1) % size;//front adelanta circularmente
        }

        //System.out.println(valueToDelete + " deleted!\n");

        return valueToDelete;//se retorna el valor a quitar
    }

    void  printQueue() {
        if (isEmpty()) return;

        int i = front;
        int offset = 0;
        int countdownTimer = Main.countdownTimer;
        int intervals = Main.intervals;

        while (true) {
            String roadName = theQueue[i];
            String roadState = (offset == 0) ? "open" : "closed";
            int remainingTime = countdownTimer + Math.max(0, offset - 1) * intervals;
// Math.max(0, offset - 1) evita valores negativos.
// Hace que el road open (offset 0) y el primer road closed (offset 1)
// compartan el mismo tiempo restante.
// A partir del segundo road closed (offset >= 2),
// cada uno suma intervalos completos de espera según su posición en la cola.

            System.out.printf("Road \"%s\" will be %s for %ds.\n\n",
                    roadName,
                    roadState,
                    remainingTime
            );

            if (i == rear) {
                break;
            }
            i = (i + 1) % size;
            offset++;
        }
    }
}