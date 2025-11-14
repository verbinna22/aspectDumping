package ru.yandex.mylogininya;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;

import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Consumer;

@Aspect
public class AnalyzingAspect {

    void scanObject(Object o, FourConsumer<Object, Integer, String, Boolean> logger) {
        List<Object> subfields = new ArrayList<>();
        List<Integer> subfieldDepth = new ArrayList<>();
        List<String> fieldNames = new ArrayList<>();
        IdentityHashMap<Object, Boolean> visited = new IdentityHashMap<>();
        subfields.add(o);
        subfieldDepth.add(0);
        fieldNames.add("object");
        while (!subfields.isEmpty()) {
            Object current = subfields.remove(subfields.size() - 1);
            int depth = subfieldDepth.remove(subfieldDepth.size() - 1);
            String fieldName = fieldNames.remove(fieldNames.size() - 1);
            logger.accept(current, depth, fieldName, visited.containsKey(current));
            if (visited.containsKey(current) || current == null) {
                continue;
            }
            visited.put(current, null);
            Class<?> cls = current.getClass();
            if (cls.isArray()) {
                if (!cls.getComponentType().isPrimitive()) {
                    int length = Array.getLength(current);
                    for (int i = 0; i < length; i++) {
                        Object elem = Array.get(current, i);
                        subfields.add(elem);
                        subfieldDepth.add(depth + 1);
                        fieldNames.add("[" + i + "]");
                    }
                }
                continue;
            }
            Field[] fields = cls.getDeclaredFields();
            for (Field field : fields) {
                Class<?> type = field.getType();
                if (!type.isPrimitive() && !java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    try {
                        field.setAccessible(true);
                        subfields.add(field.get(current));
                        subfieldDepth.add(depth + 1);
                        fieldNames.add(field.getName());
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException("incorrect use of reflection");
                    }
                }
            }
        }
    }

    void printObject(Object o, Consumer<String> printer) {
        FourConsumer<Object, Integer, String, Boolean> printerValue = (obj, depth, field, isRepeated) -> {
            String objectString = Integer.toHexString(System.identityHashCode(obj));
            printer.accept(field + " " + objectString + " " + depth + " " + ((isRepeated) ? "repeated" : "new") + "\n");
        };
        scanObject(o, printerValue);
    }

    static PrintWriter writer;

    static {
        try {
            writer = new PrintWriter("/mnt/data/MyOwnFolder/learning/p_algo/aspectAdd/aspectAdd/aspectDump.txt");
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    static final ThreadLocal<StringBuilder> log = new ThreadLocal<>();
    static Consumer<String> printer = str -> {
//        System.out.println(str);
        log.get().append(str);
//        writer.print(str);
//        writer.flush();
    };

    @Before("execution(public * *(..))")
    public void analyzeArgumentsBefore(JoinPoint joinPoint) {
        log.get().setLength(0);

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        System.out.print("*");
        try {
            signature.getMethod();
        } catch (NoClassDefFoundError e) {
            System.out.println("ERR***" + signature); //
        }
        String methodName = signature.getName();
        String className = joinPoint.getSignature().getDeclaringTypeName();
        Object[] args = joinPoint.getArgs();
        printer.accept("-------------------------------\n");
        printer.accept("BEFORE:\n");
        printer.accept(className + "::" + methodName + "\n");
        Object target = joinPoint.getTarget();
        printer.accept("this\n");
        printObject(target, printer);
        int i = 0;
        for (Object o : args) {
            printer.accept(i + "\n");
            i++;
            printObject(o, printer);
        }
        printer.accept("-------------------------------\n");
    }

    @AfterReturning(pointcut = "execution(public * *(..))", returning = "result")
    public void analyzeArgumentsAfter(JoinPoint joinPoint, Object result) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        System.out.print("*");
        try {
            signature.getMethod();
        } catch (NoClassDefFoundError e) {
            System.out.println("ERR***" + signature); //
        }
        String methodName = signature.getName();
        String className = signature.getDeclaringTypeName();
        Object[] args = joinPoint.getArgs();
        printer.accept("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@\n");
        printer.accept("AFTER:\n");
        printer.accept(className + "::" + methodName + "\n");
        Object target = joinPoint.getTarget();
        printer.accept("this\n");
        printObject(target, printer);
        int i = 0;
        for (Object o : args) {
            printer.accept(i + "\n");
            i++;
            printObject(o, printer);
        }
        printer.accept("RV\n");
        printObject(result, printer);
        printer.accept("@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@\n");

        writer.print(log.get().toString());
        writer.flush();
    }
    // grep -o "accessible: module java.base does not.*" output.txt | cut -d' ' -f6-7 | sort | uniq
    // cat output.txt | grep -B 30 -A 10 "Caused by" | less

//    @Before("execution(public * *(..))")
//    public void logMethodArguments(JoinPoint joinPoint) {
//        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
//        String methodName = signature.getMethod().getName();
//        String className = joinPoint.getSignature().getDeclaringTypeName();
//        if (joinPoint.getTarget() == null) {
//            className = "";
//        } else {
//            className = joinPoint.getTarget().getClass().getSimpleName();
//        }
//        Object[] args = joinPoint.getArgs();

//        System.out.println("=== METHOD CALL ===");
//        System.out.println("Class: " + className);
//        System.out.println("Method: " + methodName);

//        if (args.length == 0) {
//            System.out.println("Arguments: None");
//        } else {
//            System.out.println("Arguments (" + args.length + "):");
//            String[] parameterNames = signature.getParameterNames();
//            for (int i = 0; i < args.length; i++) {
//                String paramName = (parameterNames != null && i < parameterNames.length)
//                        ? parameterNames[i] : "arg" + i;
//                System.out.println("  " + paramName + " = " + formatArgument(args[i]));
//            }
//        }
//        System.out.println("===================");
//    }

//    private String formatArgument(Object arg) {
//        if (arg == null) {
//            return "null";
//        }
//
//        // Для массивов
//        if (arg.getClass().isArray()) {
//            return formatArray(arg);
//        }
//
//        // Для коллекций
//        if (arg instanceof java.util.Collection) {
//            return formatCollection((java.util.Collection<?>) arg);
//        }
//
//        // Для Map
//        if (arg instanceof java.util.Map) {
//            return formatMap((java.util.Map<?, ?>) arg);
//        }
//
//        // Для строк - ограничиваем длину
//        if (arg instanceof String) {
//            String str = (String) arg;
//            return str.length() > 100 ? str.substring(0, 100) + "..." : str;
//        }
//
//        return arg.toString();
//    }
//
//    private String formatArray(Object array) {
//        if (array instanceof Object[]) {
//            return java.util.Arrays.toString((Object[]) array);
//        } else if (array instanceof int[]) {
//            return java.util.Arrays.toString((int[]) array);
//        } else if (array instanceof long[]) {
//            return java.util.Arrays.toString((long[]) array);
//        } else if (array instanceof double[]) {
//            return java.util.Arrays.toString((double[]) array);
//        } else if (array instanceof boolean[]) {
//            return java.util.Arrays.toString((boolean[]) array);
//        } else if (array instanceof char[]) {
//            return java.util.Arrays.toString((char[]) array);
//        } else if (array instanceof byte[]) {
//            return java.util.Arrays.toString((byte[]) array);
//        } else if (array instanceof float[]) {
//            return java.util.Arrays.toString((float[]) array);
//        } else {
//            return array.toString();
//        }
//    }
//
//    private String formatCollection(java.util.Collection<?> collection) {
//        return "Collection[size=" + collection.size() + "] " + collection.toString();
//    }
//
//    private String formatMap(java.util.Map<?, ?> map) {
//        return "Map[size=" + map.size() + "] " + map.toString();
//    }
}