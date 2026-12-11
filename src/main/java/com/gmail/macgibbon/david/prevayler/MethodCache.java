package com.gmail.macgibbon.david.prevayler;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;

public class MethodCache {

	private HashMap<MethodKey, Method> cachedMethods;
	private HashMap<Class<?>, Class<?>> primitiveWrappers;
	
	public MethodCache() {
		cachedMethods = new HashMap<MethodKey, Method>();
		primitiveWrappers = new HashMap<Class<?>, Class<?>>();
		primitiveWrappers.put(Integer.TYPE, Integer.class);
		primitiveWrappers.put(Byte.TYPE, Byte.class);
		primitiveWrappers.put(Short.TYPE, Short.class);
		primitiveWrappers.put(Long.TYPE, Long.class);
		primitiveWrappers.put(Float.TYPE, Float.class);
		primitiveWrappers.put(Double.TYPE, Double.class);
		primitiveWrappers.put(Boolean.TYPE, Boolean.class);
		primitiveWrappers.put(Character.TYPE, Character.class);
	}
	
	private Method getMethod(Class<?> delegateClass, String methodName, Class<?>[] argsClasses) throws NoSuchMethodException {
		Method method = null;
		try {
			method = delegateClass.getMethod(methodName, argsClasses);
		} catch (NoSuchMethodException e) {
			Method[] possibleMethods =delegateClass.getMethods();
			method = null;
			for (Method matchableMethod : possibleMethods) {
				Class<?>[] parameterTypes = matchableMethod.getParameterTypes();
				if ((argsClasses.length == parameterTypes.length) && matchableMethod.getName().equals(methodName)) {
					method = matchableMethod;
					for (int i = 0; i < parameterTypes.length; i++) {
						Class<?> paramType = parameterTypes[i];
						Class<?> argType = argsClasses[i];
						boolean isNullMatch = argType == null && !paramType.isPrimitive();
						boolean isWrapperMatch = argType != null && paramType.isAssignableFrom(argType);
						boolean isPrimitiveMatch = paramType.isPrimitive() && primitiveWrappers.get(paramType) == argType;
						if (!(isNullMatch || isPrimitiveMatch || isWrapperMatch)) {
							method = null;
							break;
						}
					}
					if (method != null)
						break;
				}
			}
			if (method == null)
				throw e;
		}
		return method;
	}

	public Method getCachedMethod(Class<?> delegateClass, String methodName, Object[] args) throws NoSuchMethodException {
		int n = args != null ? args.length : 0;
		Class<?>[] argsClasses = new Class<?>[n];
		for (int i = 0; i < argsClasses.length; i++) {
			if (args[i] == null)
				argsClasses[i] = null;
			else
				argsClasses[i] = args[i].getClass();
		}
		MethodKey methodKey = new MethodKey( methodName, argsClasses);
		if (cachedMethods.containsKey(methodKey)) {
			return cachedMethods.get(methodKey);
		}else {
			Method method = getMethod(delegateClass, methodName, argsClasses);
			cachedMethods.put(methodKey, method);
			return method;
		}
	}
	
	@SuppressWarnings("unused")
	private class MethodKey {
		
		String methodName;
		Class<?>[] argsClasses;
		
		public MethodKey(String methodName, Class<?>[] argsClasses) {
			super();
			this.methodName = methodName;
			this.argsClasses = argsClasses;
		}

		@Override
		public int hashCode() {
			return methodName.hashCode() + Arrays.deepHashCode(argsClasses);
		}
		@Override
		public boolean equals(Object obj) {
			return (obj instanceof MethodKey) &&
					(methodName.equals(((MethodKey)obj).methodName)) &&
					Arrays.deepEquals(argsClasses, ((MethodKey)obj).argsClasses);
		}
		
		@Override
		public String toString() {
			StringBuilder sb = new StringBuilder(methodName);
			for (Class<?> clazz : argsClasses) {
				sb.append(' ');
				sb.append(clazz.getSimpleName());
			}
			return sb.toString() ;
		}		
		
	}
	
}