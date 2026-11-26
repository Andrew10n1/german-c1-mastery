import importlib.util, pathlib, tempfile, unittest, json
root=pathlib.Path(__file__).parent
def load(name):
    spec=importlib.util.spec_from_file_location(name,root/(name+".py"))
    mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod);return mod
normalize=load("benchmark_normalize")
baseline=load("benchmark_baseline")

class BenchmarkNormalizeTests(unittest.TestCase):
    def metadata(self):
        return {"is_physical":True,"manufacturer":"Google","model":"Pixel","android_release":"16","api_level":"36","build_fingerprint":"fp","cpu_abi":"arm64-v8a","commit_sha":"sha"}
    def raw(self,root,values):
        p=root/"sample-benchmarkData.json"
        p.write_text(json.dumps({"context":{"build":{"model":"Pixel","fingerprint":"fp","version":{"sdk":36}}},"benchmarks":[{"name":"coldStartup","metrics":{"timeToInitialDisplayMs":{"median":130,"runs":values},"frameDurationCpuMs":{"median":10,"runs":[8,10,12,14]}}}]}))
        return p
    def test_normalizes_metrics_and_device_identity(self):
        with tempfile.TemporaryDirectory() as d:
            root=pathlib.Path(d);p=self.raw(root,[100,120,140,160])
            result=normalize.normalize([p],self.metadata(),"sha")
            self.assertIn("Pixel|api36|fp|benchmark",result["device_key"])
            self.assertEqual(130,result["metrics"]["coldStartup"]["timeToInitialDisplayMs_median_ms"])
            self.assertEqual(160,result["metrics"]["coldStartup"]["timeToInitialDisplayMs_p95_ms"])

    def test_fallback_uses_true_median_for_even_sample_count(self):
        with tempfile.TemporaryDirectory() as d:
            p=pathlib.Path(d)/"fallback-benchmarkData.json"
            p.write_text(json.dumps({"context":{"build":{"model":"Pixel","fingerprint":"fp","version":{"sdk":36}}},"benchmarks":[{"name":"startup","metrics":{"timeToInitialDisplayMs":{"runs":[1,3,5,7]}}}]}))
            result=normalize.normalize([p],self.metadata(),"sha")
            self.assertEqual(4,result["metrics"]["startup"]["timeToInitialDisplayMs_median_ms"])

    def test_rejects_emulator_or_unverified_device(self):
        with tempfile.TemporaryDirectory() as d:
            p=self.raw(pathlib.Path(d),[1,2,3])
            meta=self.metadata();meta["is_physical"]=False
            with self.assertRaises(ValueError):normalize.normalize([p],meta,"sha")
    def test_aggregates_three_runs(self):
        reports=[]
        for n in (100,110,120):
            reports.append({"device_key":"same","app_variant":"benchmark","commit_sha":str(n),"metrics":{"startup":{"median_ms":n,"p95_ms":n+20}}})
        result=baseline.aggregate(reports)
        self.assertEqual(3,result["baseline_run_count"])
        self.assertEqual(110,result["metrics"]["startup"]["median_ms"])
        self.assertEqual(130,result["metrics"]["startup"]["p95_ms"])
    def test_rejects_mixed_device_runs(self):
        reports=[{"device_key":k,"metrics":{"m":{"median_ms":1}}} for k in ("a","a","b")]
        with self.assertRaises(ValueError):baseline.aggregate(reports)
    def test_requires_three_runs(self):
        with self.assertRaises(ValueError):baseline.aggregate([{"device_key":"x","metrics":{"m":{"median_ms":1}}}]*2)
if __name__=="__main__":unittest.main()
