// Parcial individual: el uso de IA está prohibido por las reglas del curso.
package co.edu.cue.prestalibro.servicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.edu.cue.prestalibro.modelo.Estudiante;
import co.edu.cue.prestalibro.modelo.Libro;
import co.edu.cue.prestalibro.repositorio.EstudianteRepositorio;
import co.edu.cue.prestalibro.repositorio.LibroRepositorio;
import co.edu.cue.prestalibro.repositorio.PrestamoRepositorio;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({PrestamoServicio.class, CalculadoraMulta.class})
class PrestamoIntegracionTest {

    @Autowired
    private PrestamoServicio servicio;

    @Autowired
    private EstudianteRepositorio estudiantes;

    @Autowired
    private LibroRepositorio libros;

    @Autowired
    private PrestamoRepositorio prestamos;

    @Test
    void prestarGuardaElPrestamoConFechaLimiteASieteDiasYDescuentaUnEjemplar() {
        Estudiante ana = crearEstudiante("Ana María Gómez");
        Libro tunel = crearLibro("El túnel", 2);

        DetallePrestamo prestamo = servicio.prestar(ana.getId(), tunel.getId(), LocalDate.of(2026, 12, 1));

        assertThat(prestamo.fechaLimite()).isEqualTo(LocalDate.of(2026, 12, 8));
        assertThat(prestamo.estado()).isEqualTo("ACTIVO");
        assertThat(prestamos.findById(prestamo.id())).isPresent();
        assertThat(libros.findById(tunel.getId()).orElseThrow().getEjemplaresDisponibles()).isEqualTo(1);
    }

    @Test
    void cuartoPrestamoNoPermitido() {
        Estudiante est = crearEstudiante("Estudiante de prueba");
        Libro l1 = crearLibro("Libro 1", 1);
        Libro l2 = crearLibro("Libro 2", 1);
        Libro l3 = crearLibro("Libro 3", 1);
        Libro l4 = crearLibro("Libro 4", 1);
        LocalDate fecha = LocalDate.of(2026, 12, 1);

        servicio.prestar(est.getId(), l1.getId(), fecha);
        servicio.prestar(est.getId(), l2.getId(), fecha);
        servicio.prestar(est.getId(), l3.getId(), fecha);

        assertThatThrownBy(() -> servicio.prestar(est.getId(), l4.getId(), fecha))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("El estudiante ya tiene 3 préstamos activos");
        assertThat(prestamos.countByEstudianteIdAndFechaDevolucionIsNull(est.getId())).isEqualTo(3);
    }

    @Test
    void multaYTope(){
        Estudiante est = crearEstudiante("Prueba multa y tope");
        Libro libro = crearLibro("Libro para multa", 2);

        DetallePrestamo prestamo1 = servicio.prestar(est.getId(), libro.getId(), LocalDate.of(2026, 12, 1));
        DetallePrestamo prestamo2 = servicio.prestar(est.getId(), libro.getId(), LocalDate.of(2026, 12, 1));

        DetallePrestamo prestamoDevuelto1 = servicio.devolver(prestamo1.id(), LocalDate.of(2026, 12, 11));
        DetallePrestamo prestamoDevuelto2 = servicio.devolver(prestamo2.id(), LocalDate.of(2027, 1, 15));

        assertThat(prestamoDevuelto1.multa()).isEqualTo(3000);
        assertThat(prestamoDevuelto1.estado()).isEqualTo("DEVUELTO");
        assertThat(prestamoDevuelto2.multa()).isEqualTo(20000);
    }

    @Test
    void devolverDosVeces(){
        Estudiante est = crearEstudiante("Prueba devolver dos veces");
        Libro libro = crearLibro("Libro para devolver dos veces", 1);

        DetallePrestamo prestamo = servicio.prestar(est.getId(), libro.getId(), LocalDate.of(2026, 12, 1));
        servicio.devolver(prestamo.id(), LocalDate.of(2026, 12, 5));
        assertThatThrownBy(() -> servicio.devolver(prestamo.id(), LocalDate.of(2026, 12, 20)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("El préstamo ya fue devuelto");

        assertThat(prestamos.findById(prestamo.id()).orElseThrow().getFechaDevolucion()).isEqualTo(LocalDate.of(2026, 12, 5));
    }

    // En el 1.4 caso libre se prueba el caso de un libro sin ejemplares disponibles
    @Test
    void libroSinEjemplares(){
        Estudiante est = crearEstudiante("Prueba libro sin ejemplares");
        Libro libro = crearLibro("Libro sin ejemplares", 0);

        assertThatThrownBy(() -> servicio.prestar(est.getId(), libro.getId(), LocalDate.of(2026, 12, 1)))
                .isInstanceOf(OperacionNoPermitidaException.class)
                .hasMessageContaining("El libro no tiene ejemplares disponibles");

        assertThat(prestamos.countByEstudianteIdAndFechaDevolucionIsNull(est.getId())).isEqualTo(0);
    }

    private Estudiante crearEstudiante(String nombre) {
        return estudiantes.save(new Estudiante("cod-" + nombre, nombre));
    }


    private Libro crearLibro(String titulo, int ejemplares) {
        return libros.save(new Libro("isbn-" + titulo, titulo, "Autor de prueba", ejemplares));
    }
}
