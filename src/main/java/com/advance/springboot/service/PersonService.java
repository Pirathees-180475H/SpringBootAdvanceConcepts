package com.advance.springboot.service;

import com.advance.springboot.controller.UserController;
import com.advance.springboot.entity.Patient;
import com.advance.springboot.entity.Person;
import com.advance.springboot.entity.Visit;
import com.advance.springboot.repository.PersonRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.EntityManagerFactoryUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PersonService {
    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    ApplicationContext applicationContext;

    private PersonService getSelf() {
        return applicationContext.getBean(PersonService.class);
    }

    @Autowired
    private PersonRepository personRepository;

    private static final Logger logger = LoggerFactory.getLogger(PersonService.class);

    //Shares same ENTITY MANAGER dispatcher servlet's one
    public void savePerson() {
        Person person = new Person();
        personRepository.save(person); // DB call Going
        Person personx = personRepository.findById(person.getId()).get(); // DB call not Going sice same DEFAULT EM created by Dispatcher servlet
    }

    @Transactional //Create OWN EM1
    public void savePersonTrans(){
        EntityManager em = EntityManagerFactoryUtils.getTransactionalEntityManager(entityManagerFactory);
        logger.info("Person Service :savePersonTrans : EM {}", System.identityHashCode(em));
        Person person = new Person();
        personRepository.save(person); // DB call Going
        Person personx = personRepository.findById(person.getId()).get();//DB call not going since same EM
        getSelf().getPersonTrans(personx.getId());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)//Create OWN EM2
    public void getPersonTrans(Integer id) {
        EntityManager em = EntityManagerFactoryUtils.getTransactionalEntityManager(entityManagerFactory);
        logger.info("Person Service :getPersonTrans : EM {}", System.identityHashCode(em));
        // call will go to DB if get person called, and will throw error since parent transaction suspenneded and not user stored yet, so no data in DB
    }

    public Person personSaveAndFetch(Person person) {
        return personRepository.save(person);
    }

    public Patient  patientSaveAndFetch(Person person) {
        Person savedPerson= personRepository.save(person);
        return savedPerson.getPatient();
    }

    public List<Visit> storeVisits(Person person) {
        Person savedPerson= personRepository.save(person);
        return savedPerson.getVisits();
    }

    @Transactional
    public void deletePerson(Integer id) {
        logger.info("Person Service :deletePerson");
        Person person = personRepository.findById(id).get();
        //Call for delete in repo
        personRepository.deleteByIdCustom(id);
        Person personAfterDelete = personRepository.findById(person.getId()).get();
        // Since deleteByIdCustom also under same transaction, still entity in P-Context of this method
        logger.info("Person Service :deletePerson : Person {}", System.identityHashCode(personAfterDelete));
    }

    public void deletePersonWithOutTransactional(Integer id) {
        logger.info("Person Service :deletePersonWithOutTransactional");
        Person person = personRepository.findById(id).get();
        //Call for delete in repo
        personRepository.deleteByIdCustomTransactional(id);
        //since parent don't have transaction, so deleteByIdCustomTransactional(it's own Transaction) will commits once it's deleted
        Person personAfterDelete = personRepository.findById(person.getId()).get();
        //Still personAfterDelete is in P-Context, so it's resolve here
        //So we have to add     @Modifying(flushAutomatically = true,clearAutomatically = true) to Clear from P-Context
        logger.info("Person Service :deletePersonWithOutTransactional : Person {}", System.identityHashCode(personAfterDelete));
    }
}
