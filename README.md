# Host Redirector: Burp Suite Extension

Host Redirector is a lightweight Burp Suite extension designed to seamlessly reroute traffic from one host to another. This is particularly useful for security researchers and developers who need to test production-level configurations against development or staging environments.

## Key Features
* __Target Decoupling:__ Redirect request IP address and SNI (Subject Name Indication) while keeping the original `Host` header.  
This allows you to test backend servers directly without breaking application logic that relies on the hostname.  
This is also ideal for testing WAF bypasses, Virtual Hosting configurations, or Origin-Server direct access. 
  * You can optionally toggle "Update `Host` Header" if the destination requires it.
* __Granular Routing:__ Redirect requests selectively based on request path. Match with regex.
* __HTTP/1.1 & HTTP/2 Support__
* __Transparent Proxying:__ Works across all Burp tools (Proxy, Repeater, Intruder, etc.).  
You can also choose to enable/disable specific tools.
* __Configurable UI:__ Manage multiple redirection rules through a dedicated tab in the Burp Suite UI.
* __Target Origins:__ Choose the destination's HTTP or HTTPS scheme, hostname or IP address, and optional port.
* __Debug Logging:__ Optionally log redirects to the extension's output tab.

## How It Works
Just before a request is sent out by Burp Suite, the extension checks the destination host against your configured rules. If a match is found, the extension:
1. Connects to the host, scheme, and port specified by the target origin. If no port is supplied, it uses port 80 for HTTP or 443 for HTTPS.
2. Uses the new hostname as SNI (Subject Name Indication) for HTTPS connections.
3. Optionally replaces the source hostname with the destination hostname in the HTTP `Host` header. This find-and-replace operation preserves other header content, including an existing port and injected payloads; it does not replace the port with the target origin's port.

## Configure Redirects

Add a rule in the **Redirect Hosts** tab:

1. Enter a source hostname or IP address, without a scheme or port.
2. Enter a target origin, such as `https://qa.app.com:8443/` or `http://localhost:8092/`. The port and trailing slash are optional. Paths, queries, fragments, and credentials are not allowed in the origin.
3. Optionally enter a Java regular expression for the source path. An empty field matches any path; otherwise the expression must match the entire request path, including any query string. Rules are checked from top to bottom.
4. Choose the Burp tools to enable and select **Activate Extension**. Deactivate the extension before editing the rules.

The extension logs the configured rules to its output tab when activated. Enable **Log redirects to the extension's output tab** to log each matching request's timestamp, URL (up to 75 characters), and target origin. This is intended for debugging and may reduce performance.

## Installation
Simply download the extension, load it on your Burp Suite and enjoy!

## Compare With Other Methods
There are several other methods for changing the host of the request.
Different methods are compared below:
* Find \& Replace Host Header:  
You could use the native _Match and Replace_ feature in Burp Suite to change the hostname.  

|                    | Which hostname will the server see? |
|--------------------|-------------------------------------|
| HTTP (Host Header) | :white_check_mark: New Hostname     |
| TLS (SNI)          | :x: Original Hostname               |
| TCP (IP Address)   | :x: Original IP Address             |

* Change Hostname Resolution:  
Another method is to change hostname resolution by editing `/etc/hosts` file.  
This can also be done by _Hostname resolution overrides_ feature in Burp Suite.

|                    | Which hostname will the server see? |
|--------------------|-------------------------------------|
| HTTP (Host Header) | :x: Original Hostname               |
| TLS (SNI)          | :x: Original Hostname               |
| TCP (IP Address)   | :white_check_mark: New IP Address   |

* Using Host Redirector

|                    | Which hostname will the server see?        |
|--------------------|--------------------------------------------|
| HTTP (Host Header) | :white_check_mark: New Hostname (Optional) |
| TLS (SNI)          | :white_check_mark: New Hostname            |
| TCP (IP Address)   | :white_check_mark: New IP Address          |

## Example Use Case

If you want to test how your production session cookies behave on a QA environment:

1. Add `prod.app.com` as the Source.
2. Add `https://qa.app.com` as the Target Origin, leaving the Source Path empty.
3. Activate the extension and enable Proxy.
4. Browse `https://prod.app.com` in your Burp-configured browser.
5. Burp will send matching requests to `qa.app.com` while your browser still thinks it is communicating with production. Enable **Update HTTP 'Host' header?** if the QA server requires its own hostname in that header.

![screenshot.jpg](screenshot.jpg)
