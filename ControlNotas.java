import java.sql.*;
import java.util.Scanner;

/**
 * Proyecto 2 - Control de Notas de Alumnos
 * Universidad Mariano Gálvez - Programación I
 *
 * Requisitos previos:
 *   1. MySQL corriendo en localhost:3306
 *   2. Haber ejecutado BDNotas.sql para crear la BD y las tablas
 *   3. Agregar mysql-connector-j-*.jar al classpath
 *      Ejemplo de compilación:
 *        javac -cp .;mysql-connector-j-8.x.x.jar ControlNotas.java
 *      Ejemplo de ejecución:
 *        java  -cp .;mysql-connector-j-8.x.x.jar ControlNotas
 */
public class ControlNotas {

    // ----------------------------------------------------------------
    //  CONFIGURACIÓN DE CONEXIÓN  –  ajusta usuario/contraseña si cambia
    // ----------------------------------------------------------------
    private static final String URL      = "jdbc:mysql://localhost:3306/bdnotas";
    private static final String USUARIO  = "root";
    private static final String PASSWORD = "tobibonito712";          // tu contraseña

    private static Connection conn;
    private static final Scanner sc = new Scanner(System.in);

    // ================================================================
    //  MAIN
    // ================================================================
    public static void main(String[] args) {
        conectar();
        int opcion;
        do {
            mostrarMenu();
            opcion = leerInt("Seleccione una opción: ");
            switch (opcion) {
                case 1 -> ingresarAlumno();
                case 2 -> ingresarNota();
                case 3 -> eliminarAlumno();
                case 4 -> actualizarAlumno();
                case 5 -> buscarAlumno();
                case 6 -> obtenerPromedios();
                case 7 -> listarAlumnos();
                case 8 -> System.out.println("\n¡Hasta luego!\n");
                default -> System.out.println("Opción no válida. Intente de nuevo.");
            }
        } while (opcion != 8);

        cerrarConexion();
    }

    // ================================================================
    //  CONEXIÓN
    // ================================================================
    private static void conectar() {
        try {
            conn = DriverManager.getConnection(URL, USUARIO, PASSWORD);
            System.out.println("Conexión exitosa a BDNotas.\n");
        } catch (SQLException e) {
            System.out.println("Error al conectar: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void cerrarConexion() {
        try { if (conn != null) conn.close(); }
        catch (SQLException e) { System.out.println("Error al cerrar: " + e.getMessage()); }
    }

    // ================================================================
    //  MENÚ PRINCIPAL
    // ================================================================
    private static void mostrarMenu() {
        System.out.println("\n╔══════════════════════════════════╗");
        System.out.println("║       CONTROL DE NOTAS UMG       ║");
        System.out.println("╠══════════════════════════════════╣");
        System.out.println("║  1. Ingreso de Alumnos           ║");
        System.out.println("║  2. Ingreso de Notas             ║");
        System.out.println("║  3. Eliminar Alumno              ║");
        System.out.println("║  4. Actualizar datos y notas     ║");
        System.out.println("║  5. Buscar alumno (carnet/nombre)║");
        System.out.println("║  6. Obtener Promedios            ║");
        System.out.println("║  7. Listar Alumnos               ║");
        System.out.println("║  8. Salir                        ║");
        System.out.println("╚══════════════════════════════════╝");
    }

    // ================================================================
    //  1. INGRESO DE ALUMNOS
    // ================================================================
    private static void ingresarAlumno() {
        System.out.println("\n--- INGRESO DE ALUMNO ---");
        String carnet    = leerTexto("Carnet    : ");
        String nombres   = leerTexto("Nombres   : ");
        String apellidos = leerTexto("Apellidos : ");

        String sql = "INSERT INTO alumnos (carnet, nombres, apellidos) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, carnet);
            ps.setString(2, nombres);
            ps.setString(3, apellidos);
            ps.executeUpdate();
            System.out.println("Alumno registrado exitosamente.");
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Error: ese carnet ya existe.");
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ================================================================
    //  2. INGRESO DE NOTAS
    // ================================================================
    private static void ingresarNota() {
        System.out.println("\n--- INGRESO DE NOTAS ---");
        String carnet = leerTexto("Carnet del alumno: ");

        if (!alumnoExiste(carnet)) {
            System.out.println("Alumno no encontrado. Regístrelo primero.");
            return;
        }

        String seccion = elegirSeccion();
        double nota    = leerDouble("Nota (0-100): ");

        String tabla = seccion.equals("A") ? "notas_seccion_a" : "notas_seccion_b";
        String sql   = "INSERT INTO " + tabla + " (carnet, nota) VALUES (?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, carnet);
            ps.setDouble(2, nota);
            ps.executeUpdate();
            System.out.println("Nota ingresada exitosamente en Sección " + seccion + ".");
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ================================================================
    //  3. ELIMINAR ALUMNO
    // ================================================================
    private static void eliminarAlumno() {
        System.out.println("\n--- ELIMINAR ALUMNO ---");
        System.out.println("Buscar por: 1) Carnet  2) Nombre");
        int opc = leerInt("Opción: ");

        ResultSet rs = buscarAlumnoRS(opc);
        if (rs == null) return;

        try {
            if (!rs.next()) {
                System.out.println("No se encontró ningún alumno.");
                return;
            }
            // Mostrar alumno(s) encontrado(s)
            do {
                System.out.printf("  Carnet: %-12s  Nombre: %s %s%n",
                        rs.getString("carnet"),
                        rs.getString("nombres"),
                        rs.getString("apellidos"));
            } while (rs.next());

            String carnet = leerTexto("Ingrese el carnet exacto del alumno a eliminar: ");
            System.out.print("¿Está seguro de eliminar al alumno? (S/N): ");
            String conf = sc.nextLine().trim().toUpperCase();

            if (!conf.equals("S")) {
                System.out.println("Operación cancelada.");
                return;
            }

            String sql = "DELETE FROM alumnos WHERE carnet = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, carnet);
                int filas = ps.executeUpdate();
                System.out.println(filas > 0 ? "Alumno eliminado." : "Carnet no encontrado.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ================================================================
    //  4. ACTUALIZAR DATOS Y NOTAS
    // ================================================================
    private static void actualizarAlumno() {
        System.out.println("\n--- ACTUALIZAR ALUMNO ---");
        String carnet = leerTexto("Carnet del alumno a actualizar: ");

        if (!alumnoExiste(carnet)) {
            System.out.println("Alumno no encontrado.");
            return;
        }

        System.out.println("¿Qué desea actualizar?");
        System.out.println("  1) Nombres");
        System.out.println("  2) Apellidos");
        System.out.println("  3) Nota en una sección");
        int opc = leerInt("Opción: ");

        try {
            switch (opc) {
                case 1 -> {
                    String nuevos = leerTexto("Nuevos nombres: ");
                    ejecutarUpdate("UPDATE alumnos SET nombres=? WHERE carnet=?", nuevos, carnet);
                }
                case 2 -> {
                    String nuevos = leerTexto("Nuevos apellidos: ");
                    ejecutarUpdate("UPDATE alumnos SET apellidos=? WHERE carnet=?", nuevos, carnet);
                }
                case 3 -> {
                    String seccion = elegirSeccion();
                    double nota    = leerDouble("Nueva nota: ");
                    String tabla   = seccion.equals("A") ? "notas_seccion_a" : "notas_seccion_b";
                    String sql     = "UPDATE " + tabla + " SET nota=? WHERE carnet=?";
                    ejecutarUpdate(sql, String.valueOf(nota), carnet);
                }
                default -> System.out.println("Opción no válida.");
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /** Auxiliar: ejecuta un UPDATE con dos parámetros String */
    private static void ejecutarUpdate(String sql, String val1, String val2) {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            // Si val1 es un número lo guardamos como double, si no como String
            try { ps.setDouble(1, Double.parseDouble(val1)); }
            catch (NumberFormatException e) { ps.setString(1, val1); }
            ps.setString(2, val2);
            int filas = ps.executeUpdate();
            System.out.println(filas > 0 ? "Actualización exitosa." : "No se encontró el registro.");
        } catch (SQLException e) {
            System.out.println("Error SQL: " + e.getMessage());
        }
    }

    // ================================================================
    //  5. BUSCAR ALUMNO
    // ================================================================
    private static void buscarAlumno() {
        System.out.println("\n--- BUSCAR ALUMNO ---");
        System.out.println("Buscar por: 1) Carnet  2) Nombre");
        int opc = leerInt("Opción: ");
        ResultSet rs = buscarAlumnoRS(opc);
        if (rs == null) return;

        try {
            boolean encontrado = false;
            System.out.println("\n  CARNET       NOMBRES               APELLIDOS             SECCIÓN  NOTA");
            System.out.println("  " + "-".repeat(75));
            while (rs.next()) {
                encontrado = true;
                System.out.printf("  %-12s %-22s %-22s %-8s %.2f%n",
                        rs.getString("carnet"),
                        rs.getString("nombres"),
                        rs.getString("apellidos"),
                        rs.getString("seccion") != null ? rs.getString("seccion") : "Sin asignar",
                        rs.getDouble("nota"));
            }
            if (!encontrado) System.out.println("  No se encontraron resultados.");
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /**
     * Devuelve un ResultSet con carnet, nombres, apellidos, seccion, nota
     * haciendo UNION de las dos secciones.
     */
    private static ResultSet buscarAlumnoRS(int opc) {
        String sql = """
            SELECT a.carnet, a.nombres, a.apellidos, 'A' AS seccion, n.nota
              FROM alumnos a JOIN notas_seccion_a n ON a.carnet = n.carnet
             WHERE %s
            UNION
            SELECT a.carnet, a.nombres, a.apellidos, 'B' AS seccion, n.nota
              FROM alumnos a JOIN notas_seccion_b n ON a.carnet = n.carnet
             WHERE %s
            """;
        String filtro;
        String valor;

        if (opc == 1) {
            filtro = "a.carnet = ?";
            valor  = leerTexto("Ingrese el carnet: ");
        } else {
            filtro = "CONCAT(a.nombres,' ',a.apellidos) LIKE ?";
            valor  = "%" + leerTexto("Ingrese parte del nombre: ") + "%";
        }

        String query = String.format(sql, filtro, filtro);
        try {
            PreparedStatement ps = conn.prepareStatement(query);
            ps.setString(1, valor);
            ps.setString(2, valor);
            return ps.executeQuery();
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
            return null;
        }
    }

    // ================================================================
    //  6. OBTENER PROMEDIOS
    // ================================================================
    private static void obtenerPromedios() {
        System.out.println("\n--- PROMEDIOS POR SECCIÓN ---");
        String[] secciones = {"A", "B"};
        String[] tablas    = {"notas_seccion_a", "notas_seccion_b"};

        for (int i = 0; i < 2; i++) {
            String sql = "SELECT AVG(nota) AS promedio, COUNT(*) AS total FROM " + tablas[i];
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                if (rs.next()) {
                    System.out.printf("  Sección %s → Promedio: %.2f  (Total alumnos con nota: %d)%n",
                            secciones[i],
                            rs.getDouble("promedio"),
                            rs.getInt("total"));
                }
            } catch (SQLException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    // ================================================================
    //  7. LISTAR ALUMNOS
    // ================================================================
    private static void listarAlumnos() {
        System.out.println("\n--- LISTAR ALUMNOS ---");
        String seccion = elegirSeccion();
        String tabla   = seccion.equals("A") ? "notas_seccion_a" : "notas_seccion_b";

        // Orden opcional (+10 pts)
        System.out.println("Ordenar por:");
        System.out.println("  1) Carnet   2) Nombres   3) Apellidos   4) Nota");
        int orden = leerInt("Opción (0 = sin orden): ");
        String orderBy = switch (orden) {
            case 1 -> "a.carnet";
            case 2 -> "a.nombres";
            case 3 -> "a.apellidos";
            case 4 -> "n.nota DESC";
            default -> "a.carnet";
        };

        String sql = """
            SELECT a.carnet, a.nombres, a.apellidos, n.nota
              FROM alumnos a
              JOIN %s n ON a.carnet = n.carnet
             ORDER BY %s
            """.formatted(tabla, orderBy);

        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            System.out.println("\n  Listado - Programación I  Sección " + seccion);
            System.out.println("  CARNET       NOMBRES               APELLIDOS             NOTA");
            System.out.println("  " + "-".repeat(65));
            int fila = 0;
            while (rs.next()) {
                fila++;
                System.out.printf("  %-12s %-22s %-22s %.2f%n",
                        rs.getString("carnet"),
                        rs.getString("nombres"),
                        rs.getString("apellidos"),
                        rs.getDouble("nota"));
            }
            if (fila == 0) System.out.println("  No hay alumnos en esta sección.");
            else System.out.println("  Total: " + fila + " alumno(s).");

        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    // ================================================================
    //  UTILIDADES
    // ================================================================

    /** Verifica si un carnet existe en la tabla alumnos */
    private static boolean alumnoExiste(String carnet) {
        String sql = "SELECT 1 FROM alumnos WHERE carnet = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, carnet);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    /** Pide al usuario elegir sección A o B */
    private static String elegirSeccion() {
        while (true) {
            String s = leerTexto("Sección (A/B): ").toUpperCase();
            if (s.equals("A") || s.equals("B")) return s;
            System.out.println("Ingrese A o B.");
        }
    }

    /** Lee una línea de texto no vacía */
    private static String leerTexto(String mensaje) {
        String valor;
        do {
            System.out.print(mensaje);
            valor = sc.nextLine().trim();
        } while (valor.isEmpty());
        return valor;
    }

    /** Lee un entero, repite si el input no es válido */
    private static int leerInt(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            try { return Integer.parseInt(sc.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.println("Ingrese un número entero."); }
        }
    }

    /** Lee un double, repite si el input no es válido */
    private static double leerDouble(String mensaje) {
        while (true) {
            System.out.print(mensaje);
            try { return Double.parseDouble(sc.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.println("Ingrese un número válido."); }
        }
    }
}
