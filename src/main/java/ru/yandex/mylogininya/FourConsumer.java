package ru.yandex.mylogininya;

@FunctionalInterface
interface FourConsumer<T, U, V, H> {
    void accept(T t, U u, V v, H h);
}

