package com.pawsome.rescue.features.casemanagement.repository;

import com.pawsome.rescue.features.casemanagement.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {
}