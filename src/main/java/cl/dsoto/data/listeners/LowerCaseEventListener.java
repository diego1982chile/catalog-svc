package cl.dsoto.data.listeners;

import cl.dsoto.data.entities.Product;
import org.hibernate.event.spi.PreInsertEvent;
import org.hibernate.event.spi.PreInsertEventListener;
import org.hibernate.event.spi.PreUpdateEvent;
import org.hibernate.event.spi.PreUpdateEventListener;

public class LowerCaseEventListener implements PreInsertEventListener, PreUpdateEventListener {

    @Override
    public boolean onPreInsert(PreInsertEvent event) {
        normalize(event.getEntity(), event.getState(), event.getPersister().getPropertyNames());
        return false;
    }

    @Override
    public boolean onPreUpdate(PreUpdateEvent event) {
        normalize(event.getEntity(), event.getState(), event.getPersister().getPropertyNames());
        return false;
    }

    private void normalize(Object entity, Object[] state, String[] propertyNames) {
        if (entity instanceof Product) {
            for (int i = 0; i < propertyNames.length; i++) {
                if ("name".equals(propertyNames[i])) {
                    if (state[i] != null) {
                        state[i] = ((String) state[i]).toLowerCase();
                    }
                }
            }
        }
    }
}
