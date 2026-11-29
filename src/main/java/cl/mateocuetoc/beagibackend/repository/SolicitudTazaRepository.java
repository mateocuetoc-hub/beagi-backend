package cl.mateocuetoc.beagibackend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.mateocuetoc.beagibackend.model.SolicitudTaza;

public interface SolicitudTazaRepository
        extends JpaRepository<SolicitudTaza, Long> {

    // Recupera las 100 solicitudes más recientes para administración.
    List<SolicitudTaza> findTop100ByOrderByFechaCreacionDescIdDesc();
}
