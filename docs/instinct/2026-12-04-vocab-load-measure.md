# Vocab load measurement (4 Dec 2026, Instinct)
Measurement-only test VocabLoadTimingTest on branch measure/vocab-load. It fails on purpose to print timings and the stack of any busy com.example thread. Never merged.

Result 1 (CI run 47379139661, 4 Dec 2026): in a warm fork YearExpansionLoader.load took 0 ms (cached), getAllVocabCards 5 ms (4559 cards), MainViewModel ctor 402 ms, shutdown 2300 ms. MainViewModelPersistenceFailureTest passed in about 3 s. So vocab parsing is not the slow part. Next: stack dump in the shutdown helper to catch the real hang on a cold fork.
