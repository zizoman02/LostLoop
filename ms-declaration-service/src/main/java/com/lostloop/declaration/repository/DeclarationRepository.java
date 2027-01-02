package com.lostloop.declaration.repository;

import com.lostloop.declaration.entity.Declaration;

import org.springframework.data.jpa.repository.*;

public interface DeclarationRepository extends JpaRepository<Declaration, Long> {
    @Modifying
    @Query(
            "update Declaration d set d.status='CLOTURE',d.version=d.version+1 where (d.id=:lost or"
                    + " d.id=:found) and d.status<>'CLOTURE'")
    int close(long lost, long found);
}
