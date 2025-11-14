package ru.yandex.mylogininya;

@FunctionalInterface
interface ManyConsumer<T, U, V, H, A, B> {
    void accept(T t, U u, V v, H h, A a, B b);
}

