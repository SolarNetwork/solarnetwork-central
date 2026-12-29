/* ==================================================================
 * TransactionalProxies.java - 29/12/2026 2:20:00 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.test.aop;

import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionManager;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Create AOP proxies with {@link Transactional} support applied.
 *
 * @author matt
 * @version 1.0
 */
public final class TransactionalProxies {

	private TransactionalProxies() {
		// not available
	}

	/**
	 * Create a class-based proxy of a target that honors {@link Transactional}
	 * annotations, as Spring Boot does for application beans.
	 *
	 * <p>
	 * The transactions do not use any resource like a database, so
	 * {@link TransactionSynchronizationManager} can be used to find out what
	 * kind of transaction a method runs in.
	 * </p>
	 *
	 * @param <T>
	 *        the target type
	 * @param target
	 *        the proxy target
	 * @return the proxy
	 */
	@SuppressWarnings("unchecked")
	public static <T> T transactionalProxy(T target) {
		final ProxyFactory factory = new ProxyFactory(target);
		factory.setProxyTargetClass(true);
		factory.addAdvice(
				new TransactionInterceptor((TransactionManager) new NoResourceTransactionManager(),
						new AnnotationTransactionAttributeSource()));
		return (T) factory.getProxy();
	}

	/**
	 * Transaction manager without any transactional resource.
	 */
	private static final class NoResourceTransactionManager extends AbstractPlatformTransactionManager {

		private static final long serialVersionUID = -4204951253172342912L;

		@Override
		protected Object doGetTransaction() {
			return new Object();
		}

		@Override
		protected boolean isExistingTransaction(Object transaction) {
			return TransactionSynchronizationManager.isActualTransactionActive();
		}

		@Override
		protected void doBegin(Object transaction, TransactionDefinition definition) {
			// nothing to do
		}

		@Override
		protected void doCommit(DefaultTransactionStatus status) {
			// nothing to do
		}

		@Override
		protected void doRollback(DefaultTransactionStatus status) {
			// nothing to do
		}

	}

}
