package com.leen.poc.repository;

import com.leen.poc.domain.Creator;
import org.springframework.data.jpa.repository.JpaRepository;

// 인터페이스만 선언하면 findAll(), findById() 같은 메서드를 스프링이 자동으로 만들어 준다.
public interface CreatorRepository extends JpaRepository<Creator, Long> {
}
