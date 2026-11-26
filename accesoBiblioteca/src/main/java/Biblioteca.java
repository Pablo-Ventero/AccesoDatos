import java.sql.*;
import java.time.LocalDate;
import java.util.Scanner;

/**
 * Back-end de consola para gestionar una biblioteca (JDBC + PostgreSQL).
 * Requiere el driver postgresql-XX.jar en el classpath.
 */
public class Biblioteca {

    // ===== CONFIGURACIÓN: ajusta usuario y contraseña de tu PostgreSQL =====
    private static final String URL  = "jdbc:postgresql://localhost:5432/biblioteca";
    private static final String USER = "postgres";
    private static final String PASS = "PabloVentero1";

    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        try (Connection con = DriverManager.getConnection(URL, USER, PASS)) {
            int op;
            do {
                menu();
                op = leerInt("Opción: ");
                try {
                    switch (op) {
                        case 1  -> altaLibro(con);
                        case 2  -> bajaLibro(con);
                        case 3  -> modificarLibro(con);
                        case 4  -> altaSocio(con);
                        case 5  -> bajaSocio(con);
                        case 6  -> modificarSocio(con);
                        case 7  -> buscarSocios(con);
                        case 8  -> buscarLibros(con);
                        case 9  -> prestar(con);
                        case 10 -> devolver(con);
                        case 11 -> librosPrestados(con);
                        case 12 -> prestadosPorSocio(con);
                        case 13 -> librosVencidos(con);
                        case 14 -> sociosConVencidos(con);
                        case 0  -> System.out.println("Hasta pronto.");
                        default -> System.out.println("Opción no válida.");
                    }
                } catch (SQLException e) {
                    System.out.println("Error de base de datos: " + e.getMessage());
                }
            } while (op != 0);
        } catch (SQLException e) {
            System.out.println("No se pudo conectar: " + e.getMessage());
        }
    }

    private static void menu() {
        System.out.println("""

            ===== BIBLIOTECA =====
             1. Alta libro            8. Buscar libros (título/autor)
             2. Baja libro            9. Realizar préstamo
             3. Modificar libro      10. Registrar devolución
             4. Alta socio           11. Libros prestados actualmente
             5. Baja socio           12. Nº de libros prestados a un socio
             6. Modificar socio      13. Libros con préstamo vencido
             7. Buscar socios        14. Socios con préstamos vencidos
                                      0. Salir
            """);
    }

    // ===================== LIBROS =====================

    private static void altaLibro(Connection con) throws SQLException {
        String sql = "INSERT INTO libros (titulo, autor, editorial, num_paginas, anio_edicion, num_ejemplares) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, leerTexto("Título: "));
            ps.setString(2, leerTexto("Autor: "));
            ps.setString(3, leerTexto("Editorial: "));
            ps.setInt(4, leerInt("Número de páginas: "));
            ps.setInt(5, leerInt("Año de edición: "));
            ps.setInt(6, leerInt("Número de ejemplares: "));
            ps.executeUpdate();
            System.out.println("Libro dado de alta.");
        }
    }

    private static void bajaLibro(Connection con) throws SQLException {
        int id = leerInt("ID del libro a eliminar: ");
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM libros WHERE id = ?")) {
            ps.setInt(1, id);
            System.out.println(ps.executeUpdate() > 0 ? "Libro eliminado."
                    : "No existe ningún libro con ese ID.");
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) // violación de clave foránea
                System.out.println("No se puede eliminar: el libro tiene préstamos asociados.");
            else throw e;
        }
    }

    private static void modificarLibro(Connection con) throws SQLException {
        int id = leerInt("ID del libro a modificar: ");
        System.out.println("(Deja vacío un campo para mantener su valor actual)");
        String sql = "UPDATE libros SET titulo = COALESCE(?::varchar, titulo), "
                + "autor = COALESCE(?::varchar, autor), editorial = COALESCE(?::varchar, editorial), "
                + "num_paginas = COALESCE(?::int, num_paginas), anio_edicion = COALESCE(?::int, anio_edicion), "
                + "num_ejemplares = COALESCE(?::int, num_ejemplares) WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, leerOpcional("Nuevo título: "));
            ps.setObject(2, leerOpcional("Nuevo autor: "));
            ps.setObject(3, leerOpcional("Nueva editorial: "));
            ps.setObject(4, leerIntOpcional("Nuevo nº de páginas: "));
            ps.setObject(5, leerIntOpcional("Nuevo año de edición: "));
            ps.setObject(6, leerIntOpcional("Nuevo nº de ejemplares: "));
            ps.setInt(7, id);
            System.out.println(ps.executeUpdate() > 0 ? "Libro modificado."
                    : "No existe ningún libro con ese ID.");
        }
    }

    // ===================== SOCIOS =====================

    private static void altaSocio(Connection con) throws SQLException {
        String sql = "INSERT INTO socios (nombre, apellidos, edad, direccion, telefono) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, leerTexto("Nombre: "));
            ps.setString(2, leerTexto("Apellidos: "));
            ps.setInt(3, leerInt("Edad: "));
            ps.setString(4, leerTexto("Dirección: "));
            ps.setString(5, leerTexto("Teléfono: "));
            ps.executeUpdate();
            System.out.println("Socio dado de alta.");
        }
    }

    private static void bajaSocio(Connection con) throws SQLException {
        int id = leerInt("ID del socio a eliminar: ");
        try (PreparedStatement ps = con.prepareStatement("DELETE FROM socios WHERE id = ?")) {
            ps.setInt(1, id);
            System.out.println(ps.executeUpdate() > 0 ? "Socio eliminado."
                    : "No existe ningún socio con ese ID.");
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState()))
                System.out.println("No se puede eliminar: el socio tiene préstamos asociados.");
            else throw e;
        }
    }

    private static void modificarSocio(Connection con) throws SQLException {
        int id = leerInt("ID del socio a modificar: ");
        System.out.println("(Deja vacío un campo para mantener su valor actual)");
        String sql = "UPDATE socios SET nombre = COALESCE(?::varchar, nombre), "
                + "apellidos = COALESCE(?::varchar, apellidos), edad = COALESCE(?::int, edad), "
                + "direccion = COALESCE(?::varchar, direccion), telefono = COALESCE(?::varchar, telefono) "
                + "WHERE id = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, leerOpcional("Nuevo nombre: "));
            ps.setObject(2, leerOpcional("Nuevos apellidos: "));
            ps.setObject(3, leerIntOpcional("Nueva edad: "));
            ps.setObject(4, leerOpcional("Nueva dirección: "));
            ps.setObject(5, leerOpcional("Nuevo teléfono: "));
            ps.setInt(6, id);
            System.out.println(ps.executeUpdate() > 0 ? "Socio modificado."
                    : "No existe ningún socio con ese ID.");
        }
    }

    // ===================== CONSULTAS (PreparedStatement con parámetros) =====================

    private static void buscarSocios(Connection con) throws SQLException {
        System.out.println("Buscar socios por: 1) Nombre  2) Apellidos");
        int c = leerInt("Criterio: ");
        String columna = (c == 1) ? "nombre" : "apellidos";   // columna fija, nunca viene del usuario
        String valor = leerTexto("Valor a buscar: ");
        String sql = "SELECT * FROM socios WHERE " + columna + " ILIKE ? ORDER BY apellidos, nombre";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "%" + valor + "%");
            try (ResultSet rs = ps.executeQuery()) { imprimir(rs); }
        }
    }

    private static void buscarLibros(Connection con) throws SQLException {
        System.out.println("Buscar libros por: 1) Título  2) Autor");
        int c = leerInt("Criterio: ");
        String columna = (c == 1) ? "titulo" : "autor";
        String valor = leerTexto("Valor a buscar: ");
        String sql = "SELECT * FROM libros WHERE " + columna + " ILIKE ? ORDER BY titulo";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, "%" + valor + "%");
            try (ResultSet rs = ps.executeQuery()) { imprimir(rs); }
        }
    }

    // ===================== PRÉSTAMOS =====================

    private static void prestar(Connection con) throws SQLException {
        int idLibro = leerInt("ID del libro: ");
        int idSocio = leerInt("ID del socio: ");
        int dias = leerInt("Días de préstamo: ");

        con.setAutoCommit(false);
        try {
            // Ejemplares disponibles = total - prestados sin devolver (se bloquea la fila del libro)
            String disp = "SELECT l.num_ejemplares - (SELECT COUNT(*) FROM prestamos p "
                    + "WHERE p.id_libro = l.id AND p.devuelto = FALSE) AS disponibles "
                    + "FROM libros l WHERE l.id = ? FOR UPDATE";
            int disponibles;
            try (PreparedStatement ps = con.prepareStatement(disp)) {
                ps.setInt(1, idLibro);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { System.out.println("El libro no existe."); con.rollback(); return; }
                    disponibles = rs.getInt("disponibles");
                }
            }
            if (disponibles <= 0) {
                System.out.println("No quedan ejemplares disponibles.");
                con.rollback();
                return;
            }
            try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM socios WHERE id = ?")) {
                ps.setInt(1, idSocio);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) { System.out.println("El socio no existe."); con.rollback(); return; }
                }
            }
            String ins = "INSERT INTO prestamos (id_libro, id_socio, fecha_inicio, fecha_fin) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = con.prepareStatement(ins)) {
                LocalDate hoy = LocalDate.now();
                ps.setInt(1, idLibro);
                ps.setInt(2, idSocio);
                ps.setDate(3, Date.valueOf(hoy));
                ps.setDate(4, Date.valueOf(hoy.plusDays(dias)));
                ps.executeUpdate();
            }
            con.commit();
            System.out.println("Préstamo registrado.");
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.setAutoCommit(true);
        }
    }

    private static void devolver(Connection con) throws SQLException {
        int id = leerInt("ID del préstamo a devolver: ");
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE prestamos SET devuelto = TRUE WHERE id = ? AND devuelto = FALSE")) {
            ps.setInt(1, id);
            System.out.println(ps.executeUpdate() > 0 ? "Devolución registrada."
                    : "Préstamo inexistente o ya devuelto.");
        }
    }

    // ===================== LISTADOS DE PRÉSTAMOS =====================

    private static void librosPrestados(Connection con) throws SQLException {
        String sql = "SELECT p.id AS id_prestamo, l.titulo, s.nombre, s.apellidos, p.fecha_inicio, p.fecha_fin "
                + "FROM prestamos p JOIN libros l ON l.id = p.id_libro JOIN socios s ON s.id = p.id_socio "
                + "WHERE p.devuelto = FALSE ORDER BY p.fecha_fin";
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            imprimir(rs);
        }
    }

    private static void prestadosPorSocio(Connection con) throws SQLException {
        int idSocio = leerInt("ID del socio: ");
        String sql = "SELECT COUNT(*) AS libros_prestados FROM prestamos WHERE id_socio = ? AND devuelto = FALSE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idSocio);
            try (ResultSet rs = ps.executeQuery()) { imprimir(rs); }
        }
    }

    private static void librosVencidos(Connection con) throws SQLException {
        String sql = "SELECT p.id AS id_prestamo, l.titulo, s.nombre, s.apellidos, p.fecha_fin, "
                + "(CURRENT_DATE - p.fecha_fin) AS dias_retraso "
                + "FROM prestamos p JOIN libros l ON l.id = p.id_libro JOIN socios s ON s.id = p.id_socio "
                + "WHERE p.devuelto = FALSE AND p.fecha_fin < CURRENT_DATE ORDER BY p.fecha_fin";
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            imprimir(rs);
        }
    }

    private static void sociosConVencidos(Connection con) throws SQLException {
        String sql = "SELECT DISTINCT s.id, s.nombre, s.apellidos, s.telefono "
                + "FROM socios s JOIN prestamos p ON p.id_socio = s.id "
                + "WHERE p.devuelto = FALSE AND p.fecha_fin < CURRENT_DATE ORDER BY s.apellidos, s.nombre";
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            imprimir(rs);
        }
    }

    // ===================== UTILIDADES =====================

    /** Imprime cualquier ResultSet en formato tabla simple. */
    private static void imprimir(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int n = md.getColumnCount();
        StringBuilder cab = new StringBuilder();
        for (int i = 1; i <= n; i++) cab.append(String.format("%-22s", md.getColumnLabel(i)));
        System.out.println(cab);
        System.out.println("-".repeat(Math.max(cab.length(), 10)));
        int filas = 0;
        while (rs.next()) {
            StringBuilder f = new StringBuilder();
            for (int i = 1; i <= n; i++) f.append(String.format("%-22s", rs.getString(i)));
            System.out.println(f);
            filas++;
        }
        System.out.println("(" + filas + " resultado" + (filas == 1 ? "" : "s") + ")");
    }

    private static String leerTexto(String msg) {
        System.out.print(msg);
        return sc.nextLine().trim();
    }

    private static String leerOpcional(String msg) {
        String t = leerTexto(msg);
        return t.isEmpty() ? null : t;
    }

    private static int leerInt(String msg) {
        while (true) {
            try { return Integer.parseInt(leerTexto(msg)); }
            catch (NumberFormatException e) { System.out.println("Introduce un número entero."); }
        }
    }

    private static Integer leerIntOpcional(String msg) {
        while (true) {
            String t = leerTexto(msg);
            if (t.isEmpty()) return null;
            try { return Integer.parseInt(t); }
            catch (NumberFormatException e) { System.out.println("Introduce un número entero o deja vacío."); }
        }
    }
}