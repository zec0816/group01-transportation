package com.masai.service;

import java.time.LocalDate;

import com.masai.dto.OperationsDashboard;
import com.masai.exception.FeedbackException;
import com.masai.exception.UserException;
import com.masai.model.ReportFormat;

/** Module 5 - PROVIDED interface: operations dashboard and its export (UC-30). */
public interface DashboardService {

	/** Null dates mean the last 30 days. */
	OperationsDashboard getDashboard(LocalDate from, LocalDate to, String key)
			throws FeedbackException, UserException;

	/** The dashboard as a file. */
	byte[] exportReport(LocalDate from, LocalDate to, ReportFormat format, String key)
			throws FeedbackException, UserException;
}
