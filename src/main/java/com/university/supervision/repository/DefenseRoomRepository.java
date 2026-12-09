package com.university.supervision.repository;

import com.university.supervision.entity.DefenseRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DefenseRoomRepository extends JpaRepository<DefenseRoom, Long> {
    List<DefenseRoom> findByActiveTrueOrderByBuildingAscRoomNumberAsc();
    List<DefenseRoom> findAllByOrderByBuildingAscRoomNumberAsc();
}
