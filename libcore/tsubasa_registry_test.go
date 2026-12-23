package libcore

import "testing"

func TestTsubasaEndpointRegistered(t *testing.T) {
	r := nekoboxAndroidEndpointRegistry()
	opts, ok := r.CreateOptions("tsubasa")
	if !ok {
		t.Fatal("endpoint type tsubasa not registered in libcore registry")
	}
	if _, ok := opts.(interface{}); !ok {
		t.Fatal("no options object")
	}
	t.Logf("tsubasa options type: %T", opts)
	found := false
	for _, ot := range r.OptionTypes() {
		if ot == "tsubasa" {
			found = true
		}
	}
	if !found {
		t.Fatal("OptionTypes() does not include tsubasa")
	}
	t.Log("OptionTypes:", r.OptionTypes())
}
