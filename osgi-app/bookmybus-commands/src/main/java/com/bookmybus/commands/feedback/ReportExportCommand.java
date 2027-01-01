package com.bookmybus.commands.feedback;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.apache.karaf.shell.api.action.Argument;
import org.apache.karaf.shell.api.action.Command;
import org.apache.karaf.shell.api.action.Option;
import org.apache.karaf.shell.api.action.lifecycle.Service;

import com.bookmybus.api.exception.FeedbackException;
import com.bookmybus.api.model.ReportFormat;

@Service
@Command(scope = "feedback", name = "report-export", description = "Save the dashboard as a CSV or PDF file, e.g. feedback:report-export PDF report.pdf")
public class ReportExportCommand extends FeedbackCommand {

	@Option(name = "--from", description = "First service date (default: 30 days ago)")
	String from = "-30";

	@Option(name = "--to", description = "Last service date (default: today)")
	String to = "today";

	@Option(name = "--force", description = "Replace the file if it exists")
	boolean force;

	@Argument(index = 0, name = "format", required = true, description = "CSV or PDF")
	String format;

	@Argument(index = 1, name = "file", required = true)
	String file;

	@Override
	protected void run() throws FeedbackException {
		byte[] report = feedback.exportReport(date(from), date(to), choice(ReportFormat.class, format));
		Path path = Path.of(file).toAbsolutePath();
		try {
			Files.write(path, report, StandardOpenOption.WRITE,
					force ? StandardOpenOption.CREATE : StandardOpenOption.CREATE_NEW,
					StandardOpenOption.TRUNCATE_EXISTING);
		} catch (FileAlreadyExistsException e) {
			throw new IllegalArgumentException(path + " already exists; use --force to replace it", e);
		} catch (IOException e) {
			throw new IllegalArgumentException("Could not write " + path + ": " + e.getMessage(), e);
		}
		ok("Report saved to " + path);
	}
}
