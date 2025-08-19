package cl.dsoto.config;

import cl.dsoto.data.listeners.LowerCaseEventListener;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.internal.SessionFactoryImpl;

import jakarta.inject.Inject;

@Singleton
public class HibernateListenerConfigurer {

    @Inject
    EntityManagerFactory emf;

    @PostConstruct
    void register() {
        SessionFactoryImpl sessionFactory = emf.unwrap(SessionFactoryImpl.class);
        EventListenerRegistry registry = sessionFactory.getServiceRegistry().getService(EventListenerRegistry.class);
        LowerCaseEventListener listener = new LowerCaseEventListener();

        registry.getEventListenerGroup(EventType.PRE_INSERT).appendListener(listener);
        registry.getEventListenerGroup(EventType.PRE_UPDATE).appendListener(listener);
    }
}
