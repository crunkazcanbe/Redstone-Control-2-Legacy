package cd4017be.rs_ctr2;

public class CommonProxy {

	public void preInit() {}

	public void init() {}

	/**@return true if a grid left click may be sent now (client rate limit) */
	public boolean leftClickCooldown() {
		return false;
	}

}
