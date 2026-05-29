package com.gerkovger.hephaestus.aconvert;

import com.gerkovger.hephaestus.deboild.log.HephLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class AConvert {

    private static final HephLogger log = HephLogger.INSTANCE;

    private static final Path wDir = Paths.get("").toAbsolutePath();

    private final List<String> args;

    private final List<String> fileList = new ArrayList<>();

    private final Set<Command> commands = new HashSet<>();

    private String type = "mp3";

    private String outDir;

    private int nThreads = 4;

    public AConvert(String[] args) {
        this.args = List.of(args);
        parseArgs();

        prepareCommands();

        for (Command command : commands) {
            System.out.println(command.cmd());
        }

        var t1 = System.currentTimeMillis();
        try (var runner = new FfmpegCommandRunner(nThreads)) {
            runner.runAll(commands);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        System.out.println("Done in " + (System.currentTimeMillis() - t1));
    }

    private void prepareCommands() {
        fileList.stream()
                .map(this::prepareCommand)
                .forEach(commands::add);
    }

    private Command prepareCommand(String file) {
        return new Command(
                List.of("ffmpeg", "-y", "-stats", "-stats_period", "1", "-i", enclose(file), enclose(changeExtension(file, type))),
                file);
    }

    private void parseArgs() {
        int i = 0;
        for (; i < args.size() && !args.get(i).startsWith("-"); i++) {
            var f = getPath(args.get(i));
            f.ifPresent(this::addPath);
        }
        while (i < args.size() - 1) {
            var a = args.get(i);
            if (a.startsWith("-")) {
                a = a.substring(1);
                if (a.equals("t")) {
                    type = args.get(++i);
                } else if (a.equals("outdir")) {
                    outDir = args.get(++i);
                } else if (a.equals("nt")) {
                    nThreads = Integer.parseInt(args.get(++i));
                }
            }
            i++;
        }
    }

    private void addPath(Path p) {
        if (Files.isRegularFile(p) && isAcceptable(p)) fileList.add(p.toString());
        else if (Files.isDirectory(p)) {
            try (var stream = Files.list(p)) {
                stream
                        .filter(Files::isRegularFile)
                        .filter(AConvert::isAcceptable)
                        .forEach(f -> fileList.add(f.toString()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private Optional<Path> getPath(String name) {
        if (Objects.equals(name, ".")) return Optional.of(wDir);
        var p = Path.of(name);
        if (Files.exists(p)) return Optional.of(p);
        var ap = Paths.get(wDir.toString(), name);
        if (Files.exists(p)) return Optional.of(ap);
        return Optional.empty();
    }

    public static boolean isAcceptable(Path path) {
        String name = path.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot > 0
                && FILE_EXTENSIONS.contains(name.substring(dot + 1).toLowerCase());
    }

    private static String changeExtension(String nameWExtension, String newExtension) {
        int dot = nameWExtension.lastIndexOf('.');
        return (dot > 0 ? nameWExtension.substring(0, dot) : nameWExtension) + "." + newExtension;
    }

    private static String enclose(String in) {
        return in;
//        return "\"" + in + "\"";
    }

    public static void main(String[] args) {
        log.info("Hephaestus.Aconvert v{}-{}-{}", "1.0", "blabla", "flikkflakk");
        new AConvert(args);
    }

    private static final Set<String> FILE_EXTENSIONS = Set.of(
            "aac", "ac3", "aiff", "alac", "amr", "ape", "au", "caf",
            "dts", "eac3", "flac", "gsm", "m4a", "m4b", "mka",
            "mp1", "mp2", "mp3", "mpc", "oga", "ogg", "opus",
            "ra", "rm", "spx", "tak", "tta", "voc", "wav",
            "wave", "wma", "wv"
    );

}
