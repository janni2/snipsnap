package org.snipsnap.container;

import java.util.Collection;

public interface Container {
    public <T> T getComponent(Class<T> c);
    public Object getComponent(String id);
    public <T> Collection<T> findComponents(Class<T> c);
    public boolean containsComponent(Class<?> c);
    public void addComponent(Class<?> c);
    public void init();
}
