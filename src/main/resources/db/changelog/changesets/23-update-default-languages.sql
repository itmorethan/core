--liquibase formatted sql
--changeset itmo-team:23-update-default-languages

UPDATE language
SET version     = '3.12.3',
    run_command = '/usr/bin/python3 solution.py'
WHERE name = 'Python'
  AND version = '3.8.1';

UPDATE language
SET version         = 'GCC 13.3.0 (C++17)',
    compile_command = '/usr/bin/g++ -O2 -std=c++17 solution.cpp -o solution',
    run_command     = './solution'
WHERE name = 'C++'
  AND version = 'GCC 9.2.0 (C++17)';

UPDATE language
SET version         = 'OpenJDK 21',
    compile_command = '/usr/bin/javac -encoding UTF-8 Main.java',
    run_command     = '/usr/bin/java Main'
WHERE name = 'Java'
  AND version = 'OpenJDK 13.0.1';

UPDATE language
SET version         = '1.22.2',
    compile_command = '/usr/bin/go build -o solution solution.go',
    run_command     = './solution'
WHERE name = 'Go'
  AND version = '1.13.5';

UPDATE language
SET version         = '1.75.0',
    compile_command = '/usr/bin/rustc -O solution.rs -o solution',
    run_command     = './solution'
WHERE name = 'Rust'
  AND version = '1.40.0';
