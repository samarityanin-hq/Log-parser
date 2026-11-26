package academy.incidentradar;

import academy.incidentradar.cli.Cli;
import picocli.CommandLine;

/** Точка входа в Incident Radar. */
public final class Main {
    private Main() {}

    public static void main(String[] args) {
        CommandLine cli = new CommandLine(new Cli(System.out, System.err));
        cli.setCaseInsensitiveEnumValuesAllowed(true);

        int exitCode = cli.execute(args);
        System.exit(exitCode);
    }
}
