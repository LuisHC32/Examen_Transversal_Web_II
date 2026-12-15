package com.laminas.storage;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Ejecuta trabajo de disco cuando la transacción termina.
 * Los archivos no participan de la transacción de la base.
 */
public final class AfterCommit {

	private AfterCommit() {
	}

	/** Corre {@code action} después de confirmar. Si no hay transacción, la corre ya. */
	public static void run(Runnable action) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			action.run();
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCommit() {
				action.run();
			}
		});
	}

	/** Borra trabajo de disco si la transacción se revierte. Sin transacción no hace nada. */
	public static void onRollback(Runnable action) {
		if (!TransactionSynchronizationManager.isSynchronizationActive()) {
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int status) {
				if (status == STATUS_ROLLED_BACK) {
					action.run();
				}
			}
		});
	}
}
