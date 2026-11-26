import importlib.util, pathlib, unittest
path=pathlib.Path(__file__).with_name("benchmark_compare.py")
spec=importlib.util.spec_from_file_location("benchmark_compare",path)
module=importlib.util.module_from_spec(spec);spec.loader.exec_module(module)

class BenchmarkCompareTests(unittest.TestCase):
    def test_flags_slowdown_over_threshold(self):
        b={"device_key":"pixel-8-api35","baseline_run_count":3,"metrics":{"coldStartup":{"median_ms":100,"p95_ms":120}}}
        c={"device_key":"pixel-8-api35","metrics":{"coldStartup":{"median_ms":120,"p95_ms":140}}}
        r=module.compare(b,c,0.15)
        self.assertEqual("REGRESSION",r["verdict"])
        self.assertEqual(2,len(r["regressions"]))

    def test_passes_within_threshold(self):
        b={"device_key":"same","baseline_run_count":3,"metrics":{"navigation":{"median_ms":100,"p95_ms":130}}}
        c={"device_key":"same","metrics":{"navigation":{"median_ms":110,"p95_ms":140}}}
        self.assertEqual("PASS",module.compare(b,c,0.15)["verdict"])

    def test_rejects_cross_device_comparison(self):
        b={"device_key":"one","baseline_run_count":3,"metrics":{"startup":{"median_ms":100}}}
        c={"device_key":"two","metrics":{"startup":{"median_ms":110}}}
        with self.assertRaises(ValueError): module.compare(b,c)


    def test_requires_three_baseline_runs(self):
        b={"device_key":"x","baseline_run_count":1,"metrics":{"m":{"median_ms":100}}}
        c={"device_key":"x","metrics":{"m":{"median_ms":101}}}
        with self.assertRaises(ValueError):module.compare(b,c)

    def test_rejects_empty_metrics(self):
        with self.assertRaises(ValueError): module.compare({"device_key":"x","baseline_run_count":3,"metrics":{}},{"device_key":"x","metrics":{"x":{"median_ms":1}}})

if __name__=="__main__":
    unittest.main()
