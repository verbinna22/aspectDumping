package ru.yandex.mylogininya;

@FunctionalInterface
interface ThreeConsumer<T, U, V> {
    void accept(T t, U u, V v);
}

