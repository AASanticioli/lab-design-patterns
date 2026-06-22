package br.dev.santi.gof.observer;

public interface Observer<T> {
    void update(T data);
}
