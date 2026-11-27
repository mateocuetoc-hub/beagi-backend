package cl.mateocuetoc.beagibackend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.mateocuetoc.beagibackend.model.DisenoTaza;

public interface DisenoTazaRepository
        extends JpaRepository<DisenoTaza, Long> {

    // La tienda pública mostrará únicamente diseños publicados.
    List<DisenoTaza> findByActivoTrueOrderByIdDesc();
}