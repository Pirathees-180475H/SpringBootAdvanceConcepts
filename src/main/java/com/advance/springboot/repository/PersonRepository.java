package com.advance.springboot.repository;

import com.advance.springboot.componets.User;
import com.advance.springboot.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface PersonRepository extends JpaRepository<Person, Integer> {

    @Modifying
    //@Transactional // without transactional we can't delete it will throw error // or calling method need to have transactional
    //If parent method is in Transactional, delete of this method also commited at the end of parent transaction
    @Query("DELETE FROM Person u WHERE u.id = :id")
    int deleteByIdCustom(@Param("id") Integer id);


    @Modifying(flushAutomatically = true,clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM Person u WHERE u.id = :id")
    int deleteByIdCustomTransactional(@Param("id") Integer id);

}
